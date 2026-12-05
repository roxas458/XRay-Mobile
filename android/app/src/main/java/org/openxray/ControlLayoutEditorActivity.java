package org.openxray;

import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class ControlLayoutEditorActivity extends AppCompatActivity {

    private ControlLayoutEditorView mEditorView;
    private Button mBtnReset;
    private Button mBtnCancel;
    private Button mBtnSave;
    private String mGameMode = "soc";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            android.view.WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode = android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN | android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_control_editor);

        hideSystemUI();

        mGameMode = TouchMath.mode(getIntent().getStringExtra("extra_game_mode"));
        setTitle("Controls — " + mGameMode.toUpperCase(java.util.Locale.US));
        mEditorView = findViewById(R.id.editor_canvas);
        mEditorView.setGameMode(mGameMode);
        findViewById(R.id.btn_editor_joystick).setOnClickListener(v -> showJoystickSettings());
        mBtnReset = findViewById(R.id.btn_editor_reset);
        mBtnCancel = findViewById(R.id.btn_editor_cancel);
        mBtnSave = findViewById(R.id.btn_editor_save);

        mBtnReset.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                .setTitle("Reset to Defaults?")
                .setMessage("All on-screen buttons and joystick will be restored to their original positions.")
                .setPositiveButton("Reset", (dialog, which) -> {
                    mEditorView.resetToDefaults();
                    Toast.makeText(this, "Layout reset to defaults", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
        });

        mBtnCancel.setOnClickListener(v -> finish());

        mBtnSave.setOnClickListener(v -> {
            TouchLayoutConfig.saveLayout(this, mGameMode, mEditorView.getLayoutData());
            Toast.makeText(this, "Control button layout saved!", Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    private void showJoystickSettings() {
        TouchLayoutConfig.LayoutData current = mEditorView.getLayoutData();
        android.widget.LinearLayout panel = new android.widget.LinearLayout(this);
        panel.setOrientation(android.widget.LinearLayout.VERTICAL);
        int pad = (int)(16 * getResources().getDisplayMetrics().density);
        panel.setPadding(pad, pad, pad, pad);
        android.widget.TextView sizeLabel = new android.widget.TextView(this);
        sizeLabel.setText("Joystick size");
        android.widget.SeekBar size = new android.widget.SeekBar(this);
        size.setMax(16);
        size.setProgress(Math.round(current.joyRelRadius * 100) - 8);
        android.widget.TextView deadLabel = new android.widget.TextView(this);
        deadLabel.setText("Dead zone (10–40%)");
        android.widget.SeekBar dead = new android.widget.SeekBar(this);
        dead.setMax(30);
        dead.setProgress(Math.round(current.joyDeadzone * 100) - 10);
        panel.addView(sizeLabel); panel.addView(size); panel.addView(deadLabel); panel.addView(dead);
        new AlertDialog.Builder(this).setTitle("Joystick — " + mGameMode.toUpperCase(java.util.Locale.US))
                .setView(panel).setNegativeButton("Cancel", null)
                .setPositiveButton("Apply", (dialog, which) -> {
                    current.joyRelRadius = (8 + size.getProgress()) / 100f;
                    current.joyDeadzone = (10 + dead.getProgress()) / 100f;
                    mEditorView.invalidate();
                }).show();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemUI();
        }
    }

    private void hideSystemUI() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            android.view.Window window = getWindow();
            if (window != null) {
                window.setDecorFitsSystemWindows(false);
                android.view.WindowInsetsController controller = window.getInsetsController();
                if (controller != null) {
                    controller.hide(android.view.WindowInsets.Type.statusBars() | android.view.WindowInsets.Type.navigationBars());
                    controller.setSystemBarsBehavior(android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                }
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            View decorView = getWindow().getDecorView();
            decorView.setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_FULLSCREEN
            );
        }
    }
}
