package com.example.mindcanvas.pdf;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.pdf.PdfRenderer;
import android.os.ParcelFileDescriptor;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import android.widget.Button;
import android.view.Gravity;

public class PdfViewerLayout extends FrameLayout {
    private ImageView pdfImageView;
    private HighlightOverlayView highlightOverlay;
    private Button btnPromote;
    
    private PdfRenderer pdfRenderer;
    private PdfRenderer.Page currentPage;
    private int pageIndex = 0;
    
    private List<ExtractedWordBox> extractedWords;
    private File currentPdfFile;

    public PdfViewerLayout(Context context) {
        super(context);
        init();
    }

    public PdfViewerLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        pdfImageView = new ImageView(getContext());
        pdfImageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        addView(pdfImageView, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        highlightOverlay = new HighlightOverlayView(getContext());
        addView(highlightOverlay, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        btnPromote = new Button(getContext());
        btnPromote.setText("Promote to Node");
        btnPromote.setVisibility(View.GONE);
        LayoutParams params = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        params.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        params.bottomMargin = 32;
        addView(btnPromote, params);
        
        btnPromote.setOnClickListener(v -> {
            if (promoteListener != null) {
                promoteListener.onPromote(highlightOverlay.getSelectedWords(), currentPdfFile.getAbsolutePath(), pageIndex + 1);
            }
            highlightOverlay.clearSelection();
            btnPromote.setVisibility(View.GONE);
        });
    }

    public interface OnPromoteListener {
        void onPromote(List<ExtractedWordBox> words, String pdfPath, int pageNumber);
    }
    
    private OnPromoteListener promoteListener;
    
    public void setOnPromoteListener(OnPromoteListener listener) {
        this.promoteListener = listener;
    }

    public void loadPdf(File pdfFile) throws IOException {
        this.currentPdfFile = pdfFile;
        ParcelFileDescriptor fd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY);
        pdfRenderer = new PdfRenderer(fd);
        showPage(0);
    }

    public void showPage(int index) {
        if (pdfRenderer == null || index < 0 || index >= pdfRenderer.getPageCount()) return;

        if (currentPage != null) {
            currentPage.close();
        }

        pageIndex = index;
        currentPage = pdfRenderer.openPage(index);

        // Render to bitmap
        Bitmap bitmap = Bitmap.createBitmap(getResources().getDisplayMetrics().densityDpi * currentPage.getWidth() / 72,
                getResources().getDisplayMetrics().densityDpi * currentPage.getHeight() / 72,
                Bitmap.Config.ARGB_8888);
        
        // White background
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.WHITE);
        
        currentPage.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
        pdfImageView.setImageBitmap(bitmap);

        // Extract text bounds for the page in a background thread in a real app
        extractedWords = PdfExtractor.extractWords(currentPdfFile, pageIndex + 1);
        highlightOverlay.setWords(extractedWords);
    }
    
    public void highlightSourceBounds(List<RectF> normalizedBounds) {
        highlightOverlay.setSourceHighlights(normalizedBounds);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (currentPage != null) currentPage.close();
        if (pdfRenderer != null) pdfRenderer.close();
    }

    private class HighlightOverlayView extends View {
        private List<ExtractedWordBox> words;
        private List<ExtractedWordBox> selectedWords = new ArrayList<>();
        private List<RectF> sourceHighlights = new ArrayList<>();
        private Paint highlightPaint;
        private Paint selectionPaint;
        private Paint sourceHighlightPaint;

        public HighlightOverlayView(Context context) {
            super(context);
            highlightPaint = new Paint();
            highlightPaint.setColor(Color.argb(50, 255, 255, 0)); // Very faint yellow for all text
            highlightPaint.setStyle(Paint.Style.FILL);
            
            selectionPaint = new Paint();
            selectionPaint.setColor(Color.argb(100, 0, 150, 255)); // Blue for selection
            selectionPaint.setStyle(Paint.Style.FILL);
            
            sourceHighlightPaint = new Paint();
            sourceHighlightPaint.setColor(Color.argb(120, 255, 100, 100)); // Red for source highlight
            sourceHighlightPaint.setStyle(Paint.Style.FILL);
        }

        public void setWords(List<ExtractedWordBox> words) {
            this.words = words;
            this.selectedWords.clear();
            this.sourceHighlights.clear();
            invalidate();
        }
        
        public void setSourceHighlights(List<RectF> bounds) {
            this.sourceHighlights = bounds;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (words == null) return;
            
            float scale = getResources().getDisplayMetrics().densityDpi / 72f; 
            
            for (ExtractedWordBox wordBox : words) {
                RectF mappedBounds = new RectF(
                        wordBox.boundingBox.left * scale,
                        wordBox.boundingBox.top * scale,
                        wordBox.boundingBox.right * scale,
                        wordBox.boundingBox.bottom * scale
                );
                
                if (selectedWords.contains(wordBox)) {
                    canvas.drawRect(mappedBounds, selectionPaint);
                } else {
                    canvas.drawRect(mappedBounds, highlightPaint);
                }
            }
            
            if (sourceHighlights != null) {
                for (RectF bound : sourceHighlights) {
                    RectF mappedBounds = new RectF(
                            bound.left * scale,
                            bound.top * scale,
                            bound.right * scale,
                            bound.bottom * scale
                    );
                    canvas.drawRect(mappedBounds, sourceHighlightPaint);
                }
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (words == null) return false;
            
            float x = event.getX();
            float y = event.getY();
            
            int action = event.getActionMasked();
            
            if (action == MotionEvent.ACTION_DOWN) {
                selectedWords.clear();
                checkSelection(x, y);
                return true;
            } else if (action == MotionEvent.ACTION_MOVE) {
                checkSelection(x, y);
                return true;
            } else if (action == MotionEvent.ACTION_UP) {
                if (!selectedWords.isEmpty()) {
                    btnPromote.setVisibility(View.VISIBLE);
                } else {
                    btnPromote.setVisibility(View.GONE);
                }
                return true;
            }
            
            return super.onTouchEvent(event);
        }
        
        public void clearSelection() {
            selectedWords.clear();
            invalidate();
        }
        
        private void checkSelection(float x, float y) {
            float scale = getResources().getDisplayMetrics().densityDpi / 72f; 
            for (ExtractedWordBox wordBox : words) {
                RectF mappedBounds = new RectF(
                        wordBox.boundingBox.left * scale,
                        wordBox.boundingBox.top * scale,
                        wordBox.boundingBox.right * scale,
                        wordBox.boundingBox.bottom * scale
                );
                
                // If touch intersects the box and we haven't selected it yet
                if (mappedBounds.contains(x, y) && !selectedWords.contains(wordBox)) {
                    selectedWords.add(wordBox);
                    invalidate();
                }
            }
        }
        
        public List<ExtractedWordBox> getSelectedWords() {
            return selectedWords;
        }
    }
}
