package com.example.mindcanvas.pdf;

import android.graphics.RectF;

public class ExtractedWordBox {
    public final String word;
    public final RectF boundingBox;
    public final int pageNumber;

    public ExtractedWordBox(String word, RectF boundingBox, int pageNumber) {
        this.word = word;
        this.boundingBox = boundingBox;
        this.pageNumber = pageNumber;
    }
}
