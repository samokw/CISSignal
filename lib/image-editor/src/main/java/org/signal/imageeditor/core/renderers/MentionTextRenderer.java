package org.signal.imageeditor.core.renderers;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Parcel;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;

import org.signal.core.util.DimensionUnit;
import org.signal.imageeditor.core.Bounds;
import org.signal.imageeditor.core.RendererContext;
import org.signal.imageeditor.core.SelectableRenderer;

/**
 * Renders an "@username" mention as a draggable/resizable pill overlay in the image editor.
 * Stores the recipientId so it can be extracted after editing for database persistence.
 */
public final class MentionTextRenderer extends InvalidateableRenderer implements SelectableRenderer {

  private static final float PILL_CORNER_RADIUS    = DimensionUnit.DP.toPixels(16);
  private static final float HORIZONTAL_PADDING    = DimensionUnit.DP.toPixels(14);
  private static final float VERTICAL_PADDING      = DimensionUnit.DP.toPixels(8);
  private static final float HIT_PADDING           = DimensionUnit.DP.toPixels(20);

  @NonNull
  private final String text;

  private final long recipientId;

  @ColorInt
  private final int backgroundColor;

  @ColorInt
  private final int textColor;

  private final Paint textPaint       = new Paint();
  private final Paint backgroundPaint = new Paint();
  private final RectF pillRect        = new RectF();
  private final Rect  textBounds      = new Rect();
  private boolean     selected;

  public MentionTextRenderer(@NonNull String text, long recipientId) {
    this(text, recipientId, 0xCC000000, Color.WHITE);
  }

  public MentionTextRenderer(@NonNull String text, long recipientId, @ColorInt int backgroundColor, @ColorInt int textColor) {
    this.text            = text;
    this.recipientId     = recipientId;
    this.backgroundColor = backgroundColor;
    this.textColor       = textColor;

    textPaint.setAntiAlias(true);
    textPaint.setTextSize(100);
    textPaint.setColor(textColor);
    textPaint.setTextAlign(Paint.Align.CENTER);
    textPaint.setFakeBoldText(true);

    backgroundPaint.setAntiAlias(true);
    backgroundPaint.setColor(backgroundColor);
  }

  @NonNull
  public String getText() {
    return text;
  }

  public long getRecipientId() {
    return recipientId;
  }

  @Override
  public void render(@NonNull RendererContext rendererContext) {
    super.render(rendererContext);

    Canvas canvas = rendererContext.canvas;

    textPaint.getTextBounds(text, 0, text.length(), textBounds);

    float textWidth  = textPaint.measureText(text);
    float textHeight = textBounds.height();

    float pillWidth  = textWidth + HORIZONTAL_PADDING * 2;
    float pillHeight = textHeight + VERTICAL_PADDING * 2;

    float scale = Math.min((Bounds.RIGHT - Bounds.LEFT) / pillWidth, (Bounds.BOTTOM - Bounds.TOP) / pillHeight);

    float scaledPillWidth  = pillWidth * scale;
    float scaledPillHeight = pillHeight * scale;

    float left = Bounds.CENTRE_X - scaledPillWidth / 2f;
    float top  = Bounds.CENTRE_Y - scaledPillHeight / 2f;

    pillRect.set(left, top, left + scaledPillWidth, top + scaledPillHeight);

    canvas.save();
    canvas.scale(scale, scale, Bounds.CENTRE_X, Bounds.CENTRE_Y);

    float unscaledLeft = Bounds.CENTRE_X - pillWidth / 2f;
    float unscaledTop  = Bounds.CENTRE_Y - pillHeight / 2f;
    RectF unscaledPill = new RectF(unscaledLeft, unscaledTop, unscaledLeft + pillWidth, unscaledTop + pillHeight);

    canvas.drawRoundRect(unscaledPill, PILL_CORNER_RADIUS, PILL_CORNER_RADIUS, backgroundPaint);

    float textX = Bounds.CENTRE_X;
    float textY = Bounds.CENTRE_Y + textHeight / 2f;
    canvas.drawText(text, textX, textY, textPaint);

    canvas.restore();
  }

  @Override
  public boolean hitTest(float x, float y) {
    float expandedLeft   = pillRect.left - HIT_PADDING;
    float expandedTop    = pillRect.top - HIT_PADDING;
    float expandedRight  = pillRect.right + HIT_PADDING;
    float expandedBottom = pillRect.bottom + HIT_PADDING;

    return x >= expandedLeft && x <= expandedRight && y >= expandedTop && y <= expandedBottom;
  }

  @Override
  public void onSelected(boolean selected) {
    this.selected = selected;
    invalidate();
  }

  @Override
  public void getSelectionBounds(@NonNull RectF bounds) {
    bounds.set(pillRect);
  }

  // Parcelable

  public static final Creator<MentionTextRenderer> CREATOR = new Creator<MentionTextRenderer>() {
    @Override
    public MentionTextRenderer createFromParcel(Parcel in) {
      return new MentionTextRenderer(
        in.readString(),
        in.readLong(),
        in.readInt(),
        in.readInt()
      );
    }

    @Override
    public MentionTextRenderer[] newArray(int size) {
      return new MentionTextRenderer[size];
    }
  };

  @Override
  public int describeContents() {
    return 0;
  }

  @Override
  public void writeToParcel(Parcel dest, int flags) {
    dest.writeString(text);
    dest.writeLong(recipientId);
    dest.writeInt(backgroundColor);
    dest.writeInt(textColor);
  }
}
