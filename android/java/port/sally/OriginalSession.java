package port.sally;

import android.content.Context;
import android.os.Looper;
import java.io.IOException;
import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Displayable;
import javax.microedition.midlet.MIDlet;
import javax.microedition.rms.RecordStore;

/** Host constructs the unmodified S with a direct factory only after bind. */
public final class OriginalSession implements AutoCloseable {
    public interface OriginalFactory { MIDlet construct(); }
    private final OriginalCanvasView view;
    private final Display display;
    private final MIDlet original;
    private boolean resumed, closed;

    public OriginalSession(Context context, int w, int h, OriginalFactory factory,
                           Display.Presenter secondary) throws IOException {
        requireMain();
        if (factory==null || secondary==null) throw new NullPointerException("Host hooks");
        view=new OriginalCanvasView(context,w,h);
        RecordStore.configure(context);
        Canvas.configureInitialViewport(w,h);
        display=Display.bind(context, (Displayable page) -> {
            if (page instanceof Canvas) {
                secondary.show(null);
                view.show((Canvas)page);
            } else {
                view.hideGuest();
                secondary.show(page);
            }
        });
        try {
            original=factory.construct();
            if (original==null) throw new IllegalStateException("Missing original MIDlet");
        } catch (RuntimeException | Error error) { display.unbind(); throw error; }
    }
    public OriginalCanvasView view() { return view; }
    public void resume() {
        requireMain();
        if (!closed && !resumed) { original.platformStart(); resumed=true; }
    }
    public void pause() {
        requireMain();
        if (!closed && resumed) {
            resumed=false;
            original.platformPause(); // S.pauseApp directly calls a.hideNotify.
            view.detachGuest(false);
        }
    }
    @Override public void close() {
        requireMain();
        if (closed) return;
        closed=true;
        try { original.platformDestroy(); }
        finally { display.unbind(); view.hideGuest(); }
    }
    private static void requireMain() {
        if (Looper.myLooper()!=Looper.getMainLooper()) throw new IllegalStateException("Main thread required");
    }
}
