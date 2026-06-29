package com.example.mindcanvas.pdf;

import android.graphics.RectF;
import android.util.Log;
import com.tomroush.pdfbox.pdmodel.PDDocument;
import com.tomroush.pdfbox.text.PDFTextStripper;
import com.tomroush.pdfbox.text.TextPosition;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class PdfExtractor {
    
    public static List<ExtractedWordBox> extractWords(File pdfFile, int pageNumber) {
        List<ExtractedWordBox> words = new ArrayList<>();
        PDDocument document = null;
        try {
            document = PDDocument.load(pdfFile);
            
            // PDFBox page numbers are 1-based in PDFTextStripper
            PDFTextStripper stripper = new BoundingBoxStripper(words, pageNumber);
            stripper.setStartPage(pageNumber);
            stripper.setEndPage(pageNumber);
            stripper.getText(document); // This triggers the override
            
        } catch (IOException e) {
            Log.e("PdfExtractor", "Error extracting text", e);
        } finally {
            if (document != null) {
                try {
                    document.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
        return words;
    }

    private static class BoundingBoxStripper extends PDFTextStripper {
        private final List<ExtractedWordBox> wordBoxes;
        private final int pageNumber;
        private StringBuilder currentWord = new StringBuilder();
        private float startX = -1, startY = -1, endX = -1, endY = -1;

        public BoundingBoxStripper(List<ExtractedWordBox> wordBoxes, int pageNumber) throws IOException {
            super();
            this.wordBoxes = wordBoxes;
            this.pageNumber = pageNumber;
        }

        @Override
        protected void processTextPosition(TextPosition text) {
            super.processTextPosition(text);
            String character = text.getUnicode();

            // Simple space delimiter logic for word building
            if (character != null && !character.trim().isEmpty()) {
                if (currentWord.length() == 0) {
                    startX = text.getXDirAdj();
                    startY = text.getYDirAdj() - text.getHeightDir();
                }
                currentWord.append(character);
                endX = text.getXDirAdj() + text.getWidthDirAdj();
                endY = text.getYDirAdj();
            } else {
                if (currentWord.length() > 0) {
                    // Normalizing PDFBox coordinates to a standard Top-Left origin system
                    RectF bounds = new RectF(startX, startY, endX, endY);
                    wordBoxes.add(new ExtractedWordBox(currentWord.toString(), bounds, pageNumber));
                    currentWord.setLength(0);
                }
            }
        }

        @Override
        protected void writeString(String text, List<TextPosition> textPositions) throws IOException {
            // Alternatively, loop through textPositions here to build words
            for (TextPosition pos : textPositions) {
                processTextPosition(pos);
            }
        }
    }
}
