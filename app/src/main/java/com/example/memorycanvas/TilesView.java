package com.example.memorycanvas;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class TilesView extends View {
    public interface GameListener {
        void onProgress(int foundPairs, int totalPairs);
        void onWin();
    }

    private static final int[] IMAGE_IDS = {
        R.drawable.animal_cat, R.drawable.animal_dog, R.drawable.animal_fox,
        R.drawable.animal_frog, R.drawable.animal_bear, R.drawable.animal_rabbit,
        R.drawable.animal_owl, R.drawable.animal_lion
    };
    private static final long FLIP_BACK_DELAY_MS = 1000L;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<Card> cards = new ArrayList<>();
    private final Bitmap[] images = new Bitmap[IMAGE_IDS.length];
    private final Random random = new Random();

    private int requestedCards = 12;
    private int foundPairs = 0;
    private int firstOpened = -1;
    private int secondOpened = -1;
    private boolean inputLocked = false;
    private GameListener listener;
    private float cardGap;
    private int columns;
    private int rows;

    private final Runnable hideMismatchedCards = new Runnable() {
        @Override public void run() {
            if (firstOpened >= 0 && firstOpened < cards.size()) cards.get(firstOpened).isOpen = false;
            if (secondOpened >= 0 && secondOpened < cards.size()) cards.get(secondOpened).isOpen = false;
            firstOpened = secondOpened = -1;
            inputLocked = false;
            invalidate();
        }
    };

    public TilesView(Context context) { super(context); init(); }
    public TilesView(Context context, AttributeSet attrs) { super(context, attrs); init(); }
    public TilesView(Context context, AttributeSet attrs, int defStyle) { super(context, attrs, defStyle); init(); }

    private void init() {
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        for (int i = 0; i < IMAGE_IDS.length; i++) {
            images[i] = BitmapFactory.decodeResource(getResources(), IMAGE_IDS[i]);
        }
        setBackgroundColor(Color.TRANSPARENT);
        newGame(requestedCards);
    }

    public void setGameListener(GameListener listener) {
        this.listener = listener;
        if (listener != null) listener.onProgress(foundPairs, requestedCards / 2);
    }

    public void newGame() { newGame(requestedCards); }

    public void newGame(int numberOfCards) {
        requestedCards = Math.max(8, Math.min(16, numberOfCards));
        if (requestedCards % 2 != 0) requestedCards--;
        handler.removeCallbacks(hideMismatchedCards);
        cards.clear();
        firstOpened = secondOpened = -1;
        foundPairs = 0;
        inputLocked = false;

        List<Integer> deck = new ArrayList<>();
        int pairCount = requestedCards / 2;
        List<Integer> kinds = new ArrayList<>();
        for (int i = 0; i < IMAGE_IDS.length; i++) kinds.add(i);
        Collections.shuffle(kinds, random);
        for (int i = 0; i < pairCount; i++) {
            deck.add(kinds.get(i));
            deck.add(kinds.get(i));
        }
        Collections.shuffle(deck, random);
        for (int imageIndex : deck) cards.add(new Card(imageIndex));
        if (listener != null) listener.onProgress(foundPairs, pairCount);
        requestLayout();
        invalidate();
    }

    @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = MeasureSpec.getSize(heightMeasureSpec);
        setMeasuredDimension(width, height);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0 || cards.isEmpty()) return;

        columns = 4;
        rows = (int) Math.ceil(cards.size() / (float) columns);
        float horizontalPadding = dp(12);
        float verticalPadding = dp(12);
        cardGap = dp(10);
        float cellW = (w - horizontalPadding * 2 - cardGap * (columns - 1)) / columns;
        float cellH = (h - verticalPadding * 2 - cardGap * (rows - 1)) / rows;
        float cardW = Math.min(cellW, cellH * 0.82f);
        float cardH = cardW / 0.72f;
        if (cardH > cellH) { cardH = cellH; cardW = cardH * 0.72f; }
        float totalW = columns * cardW + (columns - 1) * cardGap;
        float totalH = rows * cardH + (rows - 1) * cardGap;
        float startX = (w - totalW) / 2f;
        float startY = Math.max(verticalPadding, (h - totalH) / 2f);

        for (int i = 0; i < cards.size(); i++) {
            int row = i / columns;
            int col = i % columns;
            float left = startX + col * (cardW + cardGap);
            float top = startY + row * (cardH + cardGap);
            Card card = cards.get(i);
            card.bounds.set(left, top, left + cardW, top + cardH);
            if (!card.isMatched) drawCard(canvas, card);
        }
    }

    private void drawCard(Canvas canvas, Card card) {
        RectF r = card.bounds;
        paint.setShadowLayer(dp(3), 0, dp(2), 0x55000000);
        paint.setColor(card.isOpen ? Color.WHITE : Color.rgb(48, 71, 105));
        canvas.drawRoundRect(r, dp(13), dp(13), paint);
        paint.clearShadowLayer();

        if (card.isOpen) {
            paint.setColor(Color.rgb(255, 255, 255));
            canvas.drawRoundRect(r, dp(13), dp(13), paint);
            Bitmap bitmap = images[card.imageIndex];
            if (bitmap != null) {
                float inset = Math.min(r.width(), r.height()) * 0.10f;
                RectF dst = new RectF(r.left + inset, r.top + inset, r.right - inset, r.bottom - inset);
                canvas.drawBitmap(bitmap, null, dst, paint);
            }
        } else {
            paint.setColor(Color.rgb(91, 125, 171));
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(3));
            canvas.drawRoundRect(r, dp(13), dp(13), paint);
            paint.setStyle(Paint.Style.FILL);
            float cx = r.centerX(), cy = r.centerY();
            paint.setColor(Color.WHITE);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(Math.min(r.width(), r.height()) * 0.38f);
            canvas.drawText("?", cx, cy + paint.getTextSize() * 0.34f, paint);
        }
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() != MotionEvent.ACTION_DOWN) return true;
        if (inputLocked || foundPairs == requestedCards / 2) return true;

        for (int i = 0; i < cards.size(); i++) {
            Card card = cards.get(i);
            if (card.isMatched || card.isOpen || !card.bounds.contains(event.getX(), event.getY())) continue;
            card.isOpen = true;
            if (firstOpened == -1) {
                firstOpened = i;
            } else {
                secondOpened = i;
                inputLocked = true;
                if (cards.get(firstOpened).imageIndex == cards.get(secondOpened).imageIndex) {
                    cards.get(firstOpened).isMatched = true;
                    cards.get(secondOpened).isMatched = true;
                    foundPairs++;
                    firstOpened = secondOpened = -1;
                    inputLocked = false;
                    if (listener != null) listener.onProgress(foundPairs, requestedCards / 2);
                    if (foundPairs == requestedCards / 2 && listener != null) listener.onWin();
                } else {
                    handler.postDelayed(hideMismatchedCards, FLIP_BACK_DELAY_MS);
                }
            }
            invalidate();
            return true;
        }
        return true;
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private static class Card {
        final int imageIndex;
        final RectF bounds = new RectF();
        boolean isOpen = false;
        boolean isMatched = false;
        Card(int imageIndex) { this.imageIndex = imageIndex; }
    }
}
