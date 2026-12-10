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
        mEditorView.setNativeMobileExperience(getIntent().getBooleanExtra("extra_native_mobile_experience", false));
        findViewById(R.id.btn_editor_joystick).setOnClickListener(v -> showJoystickSettings());
        findViewById(R.id.btn_editor_buttons).setOnClickListener(v -> showButtonSettings());
        findViewById(R.id.btn_editor_presets).setOnClickListener(v -> showPresets());
        Button preview = findViewById(R.id.btn_editor_preview);
        preview.setOnClickListener(v -> {
            mEditorView.setMenuPreview(!mEditorView.isMenuPreview());
            preview.setText(mEditorView.isMenuPreview() ? "MENU HUD" : "GAME HUD");
        });
        mBtnReset = findViewById(R.id.btn_editor_reset);
        mBtnCancel = findViewById(R.id.btn_editor_cancel);
        mBtnSave = findViewById(R.id.btn_editor_save);

        mBtnReset.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                .setTitle("Reset to Defaults?")
                .setMessage("All on-screen buttons and joystick will be restored to the new Modern layout.")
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

    private void showPresets() {
        String[] labels = {"Modern / two thumbs", "Classic / original positions", "Minimal / less clutter", "Full HUD / all buttons", "Left-handed / mirrored", "Load saved profile", "Save draft as profile"};
        String[] ids = {"modern", "classic", "minimal", "full", "left"};
        new AlertDialog.Builder(this).setTitle("Replace current draft with preset")
                .setItems(labels, (dialog, index) -> {
                    if (index < ids.length) mEditorView.setLayoutData(TouchLayoutConfig.preset(ids[index]));
                    else showProfileSlots(index == ids.length + 1);
                })
                .setNegativeButton("Cancel", null).show();
    }

    private void showProfileSlots(boolean save) {
        String[] slots = new String[3];
        for (int i = 0; i < slots.length; i++) {
            boolean exists = TouchLayoutConfig.loadProfile(this, mGameMode, i + 1) != null;
            slots[i] = "Profile " + (i + 1) + (exists ? " — saved" : " — empty");
        }
        new AlertDialog.Builder(this).setTitle(save ? "Save draft to slot" : "Load profile into draft")
                .setItems(slots, (dialog, index) -> {
                    int slot = index + 1;
                    if (save) {
                        new AlertDialog.Builder(this).setTitle("Save / replace profile " + slot)
                                .setMessage("This does not change the active layout until you press Save in the editor.")
                                .setPositiveButton("Save", (d, w) -> TouchLayoutConfig.saveProfile(this, mGameMode, slot, mEditorView.getLayoutData()))
                                .setNegativeButton("Cancel", null).show();
                    } else {
                        TouchLayoutConfig.LayoutData layout = TouchLayoutConfig.loadProfile(this, mGameMode, slot);
                        if (layout != null) mEditorView.setLayoutData(layout);
                        else Toast.makeText(this, "Profile is empty", Toast.LENGTH_SHORT).show();
                    }
                }).setNegativeButton("Cancel", null).show();
    }

    private android.widget.LinearLayout settingsPanel() {
        android.widget.LinearLayout panel = new android.widget.LinearLayout(this);
        panel.setOrientation(android.widget.LinearLayout.VERTICAL);
        int pad = (int)(16 * getResources().getDisplayMetrics().density);
        panel.setPadding(pad, pad, pad, pad);
        return panel;
    }

    private android.widget.ScrollView scrollPanel(android.widget.LinearLayout panel) {
        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.addView(panel);
        return scroll;
    }

    private android.widget.SeekBar slider(android.widget.LinearLayout panel, String label, int min, int max, int value) {
        android.widget.TextView text = new android.widget.TextView(this);
        android.widget.SeekBar bar = new android.widget.SeekBar(this);
        bar.setMax(max - min);
        bar.setProgress(Math.max(0, Math.min(max - min, value - min)));
        text.setText(label + ": " + (bar.getProgress() + min) + "%");
        bar.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(android.widget.SeekBar b, int p, boolean user) { text.setText(label + ": " + (p + min) + "%"); }
            @Override public void onStartTrackingTouch(android.widget.SeekBar b) {}
            @Override public void onStopTrackingTouch(android.widget.SeekBar b) {}
        });
        panel.addView(text); panel.addView(bar);
        return bar;
    }

    private android.widget.CheckBox toggle(android.widget.LinearLayout panel, String text, boolean checked) {
        android.widget.CheckBox box = new android.widget.CheckBox(this);
        box.setText(text); box.setChecked(checked); panel.addView(box); return box;
    }

    private void showButtonSettings() {
        String selected = mEditorView.selectedId();
        if (selected != null) {
            editButton(selected);
            return;
        }
        chooseButton();
    }

    private void chooseButton() {
        java.util.ArrayList<String> ids = new java.util.ArrayList<>();
        java.util.ArrayList<String> labels = new java.util.ArrayList<>();
        for (TouchLayoutConfig.ButtonPos button : mEditorView.getLayoutData().buttons.values()) {
            if (!mEditorView.visibleInPreview(button.id)) continue;
            ids.add(button.id);
            labels.add(mEditorView.labelFor(button.id) + (button.enabled ? "" : "  (hidden)"));
        }
        new AlertDialog.Builder(this).setTitle("Select HUD button")
                .setItems(labels.toArray(new String[0]), (dialog, which) -> editButton(ids.get(which)))
                .setNegativeButton("Cancel", null).show();
    }

    private void editButton(String id) {
        TouchLayoutConfig.ButtonPos button = mEditorView.getLayoutData().buttons.get(id);
        if (button == null) return;
        mEditorView.select(id);
        android.widget.LinearLayout panel = settingsPanel();
        android.widget.CheckBox enabled = toggle(panel, "Visible and interactive", button.enabled);
        android.widget.SeekBar size = slider(panel, "Radius relative to screen height", 4, 18, Math.round(button.radius() * 100));
        android.widget.SeekBar alpha = slider(panel, "Opacity", 20, 100, Math.round(button.opacity * 100));
        android.widget.SeekBar x = slider(panel, "Horizontal position", 0, 100, Math.round(button.relX * 100));
        android.widget.SeekBar y = slider(panel, "Vertical position", 0, 100, Math.round(button.relY * 100));
        new AlertDialog.Builder(this).setTitle(mEditorView.labelFor(id))
                .setView(scrollPanel(panel)).setNegativeButton("Cancel", null)
                .setNeutralButton("All buttons", (d, w) -> chooseButton())
                .setPositiveButton("Apply", (d, w) -> {
                    button.enabled = enabled.isChecked();
                    button.customRadius = (size.getProgress() + 4) / 100f;
                    button.opacity = (alpha.getProgress() + 20) / 100f;
                    button.relX = x.getProgress() / 100f;
                    button.relY = y.getProgress() / 100f;
                    mEditorView.invalidate();
                }).show();
    }

    private void showJoystickSettings() {
        TouchLayoutConfig.LayoutData current = mEditorView.getLayoutData();
        android.widget.LinearLayout panel = settingsPanel();
        android.widget.SeekBar size = slider(panel, "Joystick radius", 8, 24, Math.round(current.joyRelRadius * 100));
        android.widget.SeekBar dead = slider(panel, "Dead zone", 10, 40, Math.round(current.joyDeadzone * 100));
        android.widget.SeekBar opacity = slider(panel, "Joystick opacity", 20, 100, Math.round(current.joyOpacity * 100));
        android.widget.SeekBar x = slider(panel, "Horizontal position", 0, 100, Math.round(current.joyRelX * 100));
        android.widget.SeekBar y = slider(panel, "Vertical position", 0, 100, Math.round(current.joyRelY * 100));
        android.widget.CheckBox floating = toggle(panel, "Floating joystick", current.floatingJoystick);
        android.widget.CheckBox invert = toggle(panel, "Invert vertical camera movement", current.invertLookY);
        android.widget.CheckBox haptics = toggle(panel, "Button vibration", current.haptics);
        new AlertDialog.Builder(this).setTitle("Movement and camera")
                .setView(scrollPanel(panel)).setNegativeButton("Cancel", null)
                .setPositiveButton("Apply", (dialog, which) -> {
                    current.joyRelRadius = (8 + size.getProgress()) / 100f;
                    current.joyDeadzone = (10 + dead.getProgress()) / 100f;
                    current.joyOpacity = (20 + opacity.getProgress()) / 100f;
                    current.joyRelX = x.getProgress() / 100f;
                    current.joyRelY = y.getProgress() / 100f;
                    current.floatingJoystick = floating.isChecked();
                    current.invertLookY = invert.isChecked();
                    current.haptics = haptics.isChecked();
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
