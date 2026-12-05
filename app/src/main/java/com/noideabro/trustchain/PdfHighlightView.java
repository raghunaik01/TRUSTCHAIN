package com.noideabro.trustchain;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import java.util.List;

public class PdfHighlightView extends View {

    private Bitmap pdfBitmap;
    private List<PdfRegionAnalyzer.Region> regions;

    private float pageWidth;
    private float pageHeight;

    private final Paint imagePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint boxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public PdfHighlightView(Context context) {
        super(context);

        boxPaint.setColor(Color.rgb(230, 150, 0));
        boxPaint.setStyle(Paint.Style.STROKE);
        boxPaint.setStrokeWidth(4f);

        fillPaint.setColor(Color.argb(45, 255, 193, 7));
        fillPaint.setStyle(Paint.Style.FILL);
    }

    public void setDocument(
            Bitmap bitmap,
            List<PdfRegionAnalyzer.Region> regions,
            float pageWidth,
            float pageHeight
    ) {
        this.pdfBitmap = bitmap;
        this.regions = regions;
        this.pageWidth = pageWidth;
        this.pageHeight = pageHeight;

        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (pdfBitmap == null ||
                pageWidth <= 0 ||
                pageHeight <= 0) {
            return;
        }

        float scale = Math.min(
                getWidth() / pageWidth,
                getHeight() / pageHeight
        );

        float displayWidth = pageWidth * scale;
        float displayHeight = pageHeight * scale;

        float offsetX = (getWidth() - displayWidth) / 2f;
        float offsetY = (getHeight() - displayHeight) / 2f;

        RectF imageRect = new RectF(
                offsetX,
                offsetY,
                offsetX + displayWidth,
                offsetY + displayHeight
        );

        canvas.drawBitmap(
                pdfBitmap,
                null,
                imageRect,
                imagePaint
        );

        if (regions == null) {
            return;
        }

        for (PdfRegionAnalyzer.Region region : regions) {

            RectF rect = new RectF(
                    offsetX + region.x * scale,
                    offsetY + region.y * scale,
                    offsetX + (region.x + region.width) * scale,
                    offsetY + (region.y + region.height) * scale
            );

            canvas.drawRect(rect, fillPaint);
            canvas.drawRect(rect, boxPaint);
        }
    }
}