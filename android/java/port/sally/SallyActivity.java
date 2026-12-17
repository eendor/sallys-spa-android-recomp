package port.sally;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import java.io.IOException;
import javax.microedition.media.Manager;
import javax.microedition.midlet.MIDlet;

/** Sole entry point. The two original obfuscated classes have default-package binary names. */
public final class SallyActivity extends Activity {
    private static final String TAG="SallyPort";
    private static final int WIDTH=640, HEIGHT=360;
    private OriginalSession session;
    private OriginalTextPresenter editor;

    private static MIDlet original() {
        try {
            return Class.forName("S").asSubclass(MIDlet.class).getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot construct original S",e);
        }
    }

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT>=28) {
            WindowManager.LayoutParams p=getWindow().getAttributes();
            p.layoutInDisplayCutoutMode=Build.VERSION.SDK_INT>=30?
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS:
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(p);
        }
        editor=new OriginalTextPresenter(this);
        try {
            MIDlet.configure(this);
            BootResources.bind(getApplicationContext().getAssets());
            System.loadLibrary("sally_aot");
            session=new OriginalSession(this,WIDTH,HEIGHT,SallyActivity::original,editor);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot initialize Sally resources",e);
        }
        setContentView(session.view());
        immersive();
        Log.i(TAG,"a72 bound; original canvas "+WIDTH+"x"+HEIGHT);
    }

    @SuppressWarnings("deprecation")
    private void immersive() {
        if (Build.VERSION.SDK_INT>=30) {
            getWindow().setDecorFitsSystemWindows(false);
            View decor=getWindow().getDecorView();
            WindowInsetsController controller=decor.getWindowInsetsController();
            if (controller!=null) {
                controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                controller.hide(WindowInsets.Type.systemBars());
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        }
    }
    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) immersive();
    }
    @Override protected void onResume() {
        super.onResume();
        Manager.visible(true);
        if (!editor.isEditing()) session.resume();
    }
    @Override protected void onPause() {
        if (!editor.isEditing()) session.pause();
        Manager.visible(false);
        super.onPause();
    }
    @Override protected void onDestroy() {
        try {
            editor.cancelPending();
            session.close();
        } finally {
            Manager.shutdown();
            MIDlet.detach(this);
            super.onDestroy();
        }
    }
}
