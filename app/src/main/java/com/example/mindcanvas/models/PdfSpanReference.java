package com.example.mindcanvas.models;

import android.graphics.RectF;
import java.util.List;

public class PdfSpanReference {
    public String pdfDocumentHash;
    public int pageNumber;
    public List<RectF> normalizedBoundingBoxes;
    public String extractedText;

    public PdfSpanReference(String pdfDocumentHash, int pageNumber, List<RectF> boundingBoxes, String extractedText) {
        this.pdfDocumentHash = pdfDocumentHash;
        this.pageNumber = pageNumber;
        this.normalizedBoundingBoxes = boundingBoxes;
        this.extractedText = extractedText;
    }
}
