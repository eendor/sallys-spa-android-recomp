package port.sally;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.text.InputFilter;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.TextBox;

/** Host presenter for the real eight-code-unit a72 name editor and its confirm action. */
public final class OriginalTextPresenter implements Display.Presenter, AutoCloseable {
    private final Activity activity;
    private AlertDialog dialog;
    private TextBox current;
    private Command pending;

    public OriginalTextPresenter(Activity activity) { this.activity=activity; }

    @SuppressWarnings("deprecation")
    @Override public void show(Displayable page) {
        if (page==current && dialog!=null && dialog.isShowing()) return;
        close();
        if (page==null) return;
        if (!(page instanceof TextBox)) throw new IllegalArgumentException("Unsupported original screen");
        TextBox box=(TextBox) page;
        if (box.platformConstraints()!=0) throw new IllegalArgumentException("Unexpected editor constraints");

        Command selected=null;
        for (Command command:box.platformCommands())
            if (command.getCommandType()==4 &&
                    (selected==null || command.getPriority()<selected.getPriority()))
                selected=command;
        if (selected==null) throw new IllegalStateException("Original confirmation command is missing");
        final Command submit=selected;

        EditText name=new EditText(activity);
        name.setSingleLine(true);
        name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        name.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(box.platformMaxSize())});
        name.setText(box.getString());
        name.setSelection(name.length());
        FrameLayout frame=new FrameLayout(activity);
        int margin=Math.round(20*activity.getResources().getDisplayMetrics().density);
        frame.setPadding(margin,0,margin,0);
        frame.addView(name);

        AlertDialog next=new AlertDialog.Builder(activity).setTitle(box.platformTitle())
                .setView(frame).setPositiveButton(submit.getLabel(),(ignored,which) -> {})
                .setCancelable(false).create();
        dialog=next;
        current=box;
        pending=submit;
        next.setOnShowListener(ignored -> {
            if (dialog!=next) return;
            next.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> commit(next,box,submit,name));
            name.requestFocus();
            name.post(() -> {
                if (dialog!=next || !name.hasFocus()) return;
                InputMethodManager ime=(InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);
                if (ime!=null) ime.showSoftInput(name,InputMethodManager.SHOW_IMPLICIT);
            });
        });
        name.setOnEditorActionListener((v,action,event) -> {
            if (action==EditorInfo.IME_ACTION_DONE || (event!=null &&
                    event.getKeyCode()==KeyEvent.KEYCODE_ENTER &&
                    event.getAction()==KeyEvent.ACTION_UP)) {
                commit(next,box,submit,name);
                return true;
            }
            return event!=null && event.getKeyCode()==KeyEvent.KEYCODE_ENTER;
        });
        Window window=next.getWindow();
        if (window!=null) window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        next.show();
    }

    private void commit(AlertDialog expected,TextBox box,Command command,EditText name) {
        if (dialog!=expected || current!=box) return;
        String value=name.getText().toString();
        close();
        box.platformCommit(command,value);
    }

    public boolean isEditing() { return current!=null; }
    public void cancelPending() {
        TextBox box=current;
        Command command=pending;
        close();
        if (box!=null && command!=null) box.platformCommit(command,box.getString());
    }

    @Override public void close() {
        AlertDialog old=dialog;
        dialog=null;
        current=null;
        pending=null;
        if (old!=null) old.dismiss();
    }
}
