package com.lessonparser.service.impl;

import com.lessonparser.service.FileContentExtractor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Service;

import java.io.FileInputStream;

@Slf4j
@Service
public class FileContentExtractorImpl implements FileContentExtractor {

    @Override
    public String extractContent(String filePath, String fileType) {
        return switch (fileType.toLowerCase()) {
            case "pdf" -> extractPdf(filePath);
            case "doc", "docx" -> extractWord(filePath, fileType);
            default -> throw new IllegalArgumentException("Unsupported file type: " + fileType);
        };
    }

    private String extractPdf(String filePath) {
        try (PDDocument document = PDDocument.load(new java.io.File(filePath))) {
            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(document);
            log.info("PDF extracted {} characters", text.length());
            return text;
        } catch (Exception e) {
            throw new RuntimeException("PDF extraction failed: " + e.getMessage(), e);
        }
    }

    private String extractWord(String filePath, String fileType) {
        try {
            if ("doc".equalsIgnoreCase(fileType)) {
                try (FileInputStream fis = new FileInputStream(filePath)) {
                    HWPFDocument document = new HWPFDocument(fis);
                    WordExtractor extractor = new WordExtractor(document);
                    String text = extractor.getText();
                    extractor.close();
                    log.info("DOC extracted {} characters", text != null ? text.length() : 0);
                    return text;
                }
            } else {
                try (FileInputStream fis = new FileInputStream(filePath)) {
                    XWPFDocument document = new XWPFDocument(fis);
                    StringBuilder sb = new StringBuilder();
                    document.getParagraphs().forEach(p -> sb.append(p.getText()).append("\n"));
                    log.info("DOCX extracted {} characters", sb.length());
                    return sb.toString();
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Word extraction failed: " + e.getMessage(), e);
        }
    }
}
