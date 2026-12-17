package port.sally;

import android.content.Context;
import android.graphics.Color;
import android.view.MotionEvent;
import android.view.View;
import javax.microedition.lcdui.Canvas;

/** Android host for the original a72 GameCanvas. No synthetic gameplay. */
public final class OriginalCanvasView extends View implements Canvas.Host {
    private final int logicalWidth, logicalHeight;
    private Canvas guest;
    private int finger = -1, lastX, lastY;

    public OriginalCanvasView(Context context, int logicalWidth, int logicalHeight) {
        super(context);
        if (logicalWidth < 1 || logicalHeight < 1) throw new IllegalArgumentException("Invalid logical size");
        this.logicalWidth = logicalWidth;
        this.logicalHeight = logicalHeight;
        setPointerIcon(android.view.PointerIcon.getSystemIcon(context,android.view.PointerIcon.TYPE_NULL));
        setFocusable(true);
        setFocusableInTouchMode(true);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    public void show(Canvas canvas) {
        if (guest == canvas) return;
        hideGuest();
        guest=canvas;
        if (guest != null) {
            guest.attachHost(this);
            guest.platformShown();
        }
        invalidate();
    }

    public void hideGuest() { detachGuest(true); }

    public void detachGuest(boolean notify) {
        Canvas previous=guest;
        if (previous != null) {
            cancelPress();
            guest=null;
            if (notify) previous.platformHidden();
            previous.attachHost(null);
        }
    }

    @Override public int logicalWidth() { return logicalWidth; }
    @Override public int logicalHeight() { return logicalHeight; }
    @Override public void requestPaint() { postInvalidateOnAnimation(); }

    @Override protected void onDraw(android.graphics.Canvas target) {
        super.onDraw(target);
        target.drawColor(Color.BLACK);
        Canvas current=guest;
        if (current == null || getWidth()==0 || getHeight()==0) return;
        int checkpoint=target.save();
        try {
            target.scale((float)getWidth()/logicalWidth, (float)getHeight()/logicalHeight);
            target.clipRect(0,0,logicalWidth,logicalHeight);
            current.platformBlit(target);
        } finally { target.restoreToCount(checkpoint); }
    }

    private void cancelPress() {
        if (finger < 0) return;
        finger=-1;
        if (guest != null) guest.platformCancelPointer();
    }

    private void deliver(MotionEvent e, int index, int action) {
        lastX=ViewportMap.map(e.getX(index), getWidth(), logicalWidth);
        lastY=ViewportMap.map(e.getY(index), getHeight(), logicalHeight);
        guest.platformPointer(action,lastX,lastY);
        requestPaint();
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (guest == null || getWidth() <= 0 || getHeight() <= 0) return false;
        int action = event.getActionMasked(), index = event.getActionIndex();
        if (action == MotionEvent.ACTION_DOWN) {
            cancelPress();
            finger=event.getPointerId(index);
            deliver(event,index,0);
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP) {
            if (finger == event.getPointerId(index)) {
                finger=-1;
                deliver(event,index,1);
                performClick();
            }
        } else if (action == MotionEvent.ACTION_MOVE) {
            int active = event.findPointerIndex(finger);
            if (active >= 0) deliver(event,active,2);
        } else if (action == MotionEvent.ACTION_CANCEL) {
            cancelPress();
        }
        return true;
    }

    @Override public boolean performClick() { return super.performClick(); }
}
