package com.interviewiq.util;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

@Component
public class ResumeParserUtil {
  /**
   * Loads PDF bytes with PDFBox, extracts their text with PDFTextStripper, and trims surrounding
   * whitespace.
   */
  public String extract(byte[] content) throws java.io.IOException {
    try (var pdf = Loader.loadPDF(content)) {
      return new PDFTextStripper().getText(pdf).trim();
    }
  }
}
