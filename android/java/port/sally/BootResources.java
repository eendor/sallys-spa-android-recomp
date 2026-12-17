package port.sally;

import android.content.res.AssetManager;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;

/** Explicit APK resource ingress for the original a72 streams. */
public final class BootResources {
    private static volatile AssetManager assets;
    private BootResources() {}
    static void bind(AssetManager manager) { assets=manager; }

    public static DataInputStream open(String name,long offset) throws IOException {
        if (name==null || !name.matches("i|l|p|s|b0|g(?:[0-9]|1[0-9]|2[0-8])"))
            throw new IOException("Unknown original Sally asset: "+name);
        AssetManager manager=assets;
        if (manager==null) throw new IOException("Sally assets were not bound");
        DataInputStream stream=new DataInputStream(new BufferedInputStream(
                manager.open("sally-data/"+name,AssetManager.ACCESS_RANDOM)));
        try {
            seekFully(stream,offset);
            return stream;
        } catch (IOException | RuntimeException failure) {
            try { stream.close(); } catch (IOException close) { failure.addSuppressed(close); }
            throw failure;
        }
    }

    static void seekFully(InputStream stream,long left) throws IOException {
        if (left<0) throw new IOException("Negative Sally asset offset");
        while (left>0) {
            long moved=stream.skip(left);
            if (moved==0) {
                if (stream.read()<0) throw new EOFException("Sally asset ends before requested offset");
                moved=1;
            }
            left-=moved;
        }
    }
}
