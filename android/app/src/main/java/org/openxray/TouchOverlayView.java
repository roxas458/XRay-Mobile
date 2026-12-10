package org.openxray;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.DisplayCutout;
import android.os.Build;

import org.libsdl.app.SDLActivity;

import java.util.ArrayList;
import java.util.List;

public class TouchOverlayView extends View {

    public static final int TYPE_DEFAULT = 0;
    public static final int TYPE_LMB = 1;
    public static final int TYPE_RMB = 2;
    public static final int TYPE_MEDKIT = 3;
    public static final int TYPE_BANDAGE = 4;
    public static final int TYPE_QE = 5;
    public static final int TYPE_WEAPON = 6;
    public static final int TYPE_DETECTOR = 7;

    public static class TouchButton {
        public String id;
        public String label;
        public int keyCode;
        public boolean isMouseLeft;
        public boolean isMouseRight;
        public int buttonType = TYPE_DEFAULT;
        public RectF bounds;
        public float cx;
        public float cy;
        public float radius;
        public boolean isPressed;
        public float opacity = 1f;
        public int pointerId = -1;

        public TouchButton(String id, String label, int keyCode, float x, float y, float radius, int buttonType) {
            this.id = id;
            this.label = label;
            this.keyCode = keyCode;
            this.cx = x;
            this.cy = y;
            this.radius = radius;
            this.buttonType = buttonType;
            this.bounds = new RectF(x - radius, y - radius, x + radius, y + radius);
        }

        public TouchButton(String id, String label, boolean isLeft, float x, float y, float radius) {
            this.id = id;
            this.label = label;
            if (isLeft) {
                this.isMouseLeft = true;
                this.buttonType = TYPE_LMB;
            } else {
                this.isMouseRight = true;
                this.buttonType = TYPE_RMB;
            }
            this.cx = x;
            this.cy = y;
            this.radius = radius;
            this.bounds = new RectF(x - radius, y - radius, x + radius, y + radius);
        }

        public void setCenter(float x, float y) {
            this.cx = x;
            this.cy = y;
            this.bounds.set(x - radius, y - radius, x + radius, y + radius);
        }

        public boolean contains(float x, float y) {
            return bounds.contains(x, y);
        }

        public boolean containsWithMargin(float x, float y, float margin) {
            return (x >= bounds.left - margin && x <= bounds.right + margin &&
                    y >= bounds.top - margin && y <= bounds.bottom + margin);
        }
    }

    private final Paint mBasePaint;
    private final Paint mThumbPaint;
    private final Paint mThumbDotPaint;

    private final Paint mButtonPaint;
    private final Paint mButtonStrokePaint;
    private final Paint mButtonPressedPaint;

    private final Paint mLkmPaint;
    private final Paint mLkmStrokePaint;
    private final Paint mLkmPressedPaint;

    private final Paint mPkmPaint;
    private final Paint mPkmStrokePaint;
    private final Paint mPkmPressedPaint;

    private final Paint mMedkitPaint;
    private final Paint mMedkitStrokePaint;
    private final Paint mMedkitPressedPaint;

    private final Paint mBandagePaint;
    private final Paint mBandageStrokePaint;
    private final Paint mBandagePressedPaint;

    private final Paint mQePaint;
    private final Paint mQeStrokePaint;
    private final Paint mQePressedPaint;

    private final Paint mWeaponPaint;
    private final Paint mWeaponStrokePaint;
    private final Paint mWeaponPressedPaint;

    private final Paint mDetectorPaint;
    private final Paint mDetectorStrokePaint;
    private final Paint mDetectorPressedPaint;

    private final Paint mTextPaint;

    // Joystick state
    private float mJoyBaseX = 0;
    private float mJoyBaseY = 0;
    private float mJoyThumbX = 0;
    private float mJoyThumbY = 0;
    private float mJoyRadius = 140;
    private int mJoyPointerId = -1;
    private boolean mJoyActive = false;

    // Joystick keys currently pressed
    private boolean mKeyW = false;
    private boolean mKeyA = false;
    private boolean mKeyS = false;
    private boolean mKeyD = false;

    // Camera look / Trackpad state
    private int mLookPointerId = -1;
    private float mLastLookX = 0;
    private float mLastLookY = 0;
    private float mLookSensitivity = 1.6f;
    private float mJoyDeadzone = 0.18f;
    private float mJoyHomeX, mJoyHomeY, mJoyOpacity = 1f;
    private float mJoyTouchOffsetX, mJoyTouchOffsetY;
    private boolean mFloatingJoystick, mInvertLookY, mHaptics = true;
    private String mGameMode = "soc";
    private boolean mInputEnabled = false;
    private final TouchMath.MotionAccumulator mLookMotion = new TouchMath.MotionAccumulator();
    private final MobileUiPolicy.MenuGesture mMenuGesture = new MobileUiPolicy.MenuGesture();
    private final RectF mModeBounds = new RectF();
    private final Paint mModePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mModeText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private MobileUiPolicy.SafeArea mSafeArea = new MobileUiPolicy.SafeArea(1, 1, 0, 0, 0, 0);
    private int mInsetLeft, mInsetTop, mInsetRight, mInsetBottom;
    private boolean mMenuMode;
    private int mModePointerId = -1;

    // Mouse button bitmask currently active
    private int mCurrentMouseButtonState = 0;

    private final List<TouchButton> mButtons = new ArrayList<>();
    private boolean mInitialized = false;

    private float mButtonScale = 1.0f;
    private float mOverlayAlpha = 0.6f;

    // Artifact detector button (CoP/Clear Sky only — SoC has no detector slot).
    private boolean mDetectorEnabled = false;

    /** Explicit user-selected mode; no assumption about native menu visibility. */
    public void setMenuMode(boolean menu) {
        if (mMenuMode == menu) return;
        mMenuMode = menu;
        reloadLayout();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        requestApplyInsets();
    }

    @Override
    public WindowInsets onApplyWindowInsets(WindowInsets insets) {
        int left = 0, top = 0, right = 0, bottom = 0;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            DisplayCutout cutout = insets.getDisplayCutout();
            if (cutout != null) {
                left = cutout.getSafeInsetLeft(); top = cutout.getSafeInsetTop();
                right = cutout.getSafeInsetRight(); bottom = cutout.getSafeInsetBottom();
            }
        }
        if (left != mInsetLeft || top != mInsetTop || right != mInsetRight || bottom != mInsetBottom) {
            mInsetLeft = left; mInsetTop = top; mInsetRight = right; mInsetBottom = bottom;
            reloadLayout();
        }
        return super.onApplyWindowInsets(insets);
    }

    public void setGameMode(String mode) {
        mGameMode = TouchMath.mode(mode);
        reloadLayout();
    }

    public void setInputEnabled(boolean enabled) {
        if (!enabled) releaseAllInputs();
        mInputEnabled = enabled;
    }

    public void setDetectorEnabled(boolean enabled) {
        this.mDetectorEnabled = enabled;
        reloadLayout();
    }

    public TouchOverlayView(Context context) {
        super(context);

        mBasePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mBasePaint.setStyle(Paint.Style.STROKE);
        mBasePaint.setStrokeWidth(5);

        mThumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mThumbPaint.setStyle(Paint.Style.FILL);

        mThumbDotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mThumbDotPaint.setStyle(Paint.Style.FILL);

        // Default buttons
        mButtonPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mButtonPaint.setStyle(Paint.Style.FILL);
        mButtonStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mButtonStrokePaint.setStyle(Paint.Style.STROKE);
        mButtonStrokePaint.setStrokeWidth(3);
        mButtonPressedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mButtonPressedPaint.setStyle(Paint.Style.FILL);

        // LMB
        mLkmPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mLkmPaint.setStyle(Paint.Style.FILL);
        mLkmStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mLkmStrokePaint.setStyle(Paint.Style.STROKE);
        mLkmStrokePaint.setStrokeWidth(5);
        mLkmPressedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mLkmPressedPaint.setStyle(Paint.Style.FILL);

        // RMB
        mPkmPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mPkmPaint.setStyle(Paint.Style.FILL);
        mPkmStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mPkmStrokePaint.setStyle(Paint.Style.STROKE);
        mPkmStrokePaint.setStrokeWidth(5);
        mPkmPressedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mPkmPressedPaint.setStyle(Paint.Style.FILL);

        // Medkit (Red/Coral)
        mMedkitPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mMedkitPaint.setStyle(Paint.Style.FILL);
        mMedkitStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mMedkitStrokePaint.setStyle(Paint.Style.STROKE);
        mMedkitStrokePaint.setStrokeWidth(4);
        mMedkitPressedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mMedkitPressedPaint.setStyle(Paint.Style.FILL);

        // Bandage (Teal/Cyan)
        mBandagePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mBandagePaint.setStyle(Paint.Style.FILL);
        mBandageStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mBandageStrokePaint.setStyle(Paint.Style.STROKE);
        mBandageStrokePaint.setStrokeWidth(4);
        mBandagePressedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mBandagePressedPaint.setStyle(Paint.Style.FILL);

        // Q/E (Purple/Violet)
        mQePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mQePaint.setStyle(Paint.Style.FILL);
        mQeStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mQeStrokePaint.setStyle(Paint.Style.STROKE);
        mQeStrokePaint.setStrokeWidth(4);
        mQePressedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mQePressedPaint.setStyle(Paint.Style.FILL);

        // Weapon (Amber/Charcoal)
        mWeaponPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mWeaponPaint.setStyle(Paint.Style.FILL);
        mWeaponStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mWeaponStrokePaint.setStyle(Paint.Style.STROKE);
        mWeaponStrokePaint.setStrokeWidth(3);
        mWeaponPressedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mWeaponPressedPaint.setStyle(Paint.Style.FILL);

        // Detector (Lime Green / Dark Olive)
        mDetectorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mDetectorPaint.setStyle(Paint.Style.FILL);
        mDetectorStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mDetectorStrokePaint.setStyle(Paint.Style.STROKE);
        mDetectorStrokePaint.setStrokeWidth(3);
        mDetectorPressedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mDetectorPressedPaint.setStyle(Paint.Style.FILL);

        mTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mTextPaint.setTextAlign(Paint.Align.CENTER);
        mTextPaint.setTypeface(Typeface.DEFAULT_BOLD);
        mTextPaint.setShadowLayer(1.5f, 0f, 1f, Color.BLACK);
        mModeText.setTextAlign(Paint.Align.CENTER);
        mModeText.setTypeface(Typeface.DEFAULT_BOLD);
        mModeText.setColor(Color.WHITE);
        mModePaint.setColor(Color.argb(230, 29, 34, 30));

        updatePaints();
    }

    private void updatePaints() {
        int a = (int) (mOverlayAlpha * 255);

        mBasePaint.setColor(Color.argb((int) (a * 0.45f), 255, 255, 255));
        mThumbPaint.setColor(Color.argb((int) (a * 0.55f), 255, 255, 255));
        mThumbDotPaint.setColor(Color.argb((int) (a * 0.90f), 255, 255, 255));

        // Default buttons
        mButtonPaint.setColor(Color.argb((int) (a * 0.65f), 27, 35, 29));
        mButtonStrokePaint.setColor(Color.argb((int) (a * 0.85f), 202, 195, 151));
        mButtonPressedPaint.setColor(Color.argb((int) (a * 0.85f), 220, 130, 25));

        // LMB (Fire / Primary Action - Amber Orange)
        mLkmPaint.setColor(Color.argb((int) (a * 0.60f), 65, 38, 12));
        mLkmStrokePaint.setColor(Color.argb((int) (a * 0.95f), 255, 160, 20));
        mLkmPressedPaint.setColor(Color.argb((int) (a * 0.95f), 255, 140, 0));

        // RMB (Aim / Secondary Action - Cyan Blue)
        mPkmPaint.setColor(Color.argb((int) (a * 0.60f), 12, 45, 65));
        mPkmStrokePaint.setColor(Color.argb((int) (a * 0.95f), 0, 195, 225));
        mPkmPressedPaint.setColor(Color.argb((int) (a * 0.95f), 0, 180, 220));

        // Medkit (Crimson Red / Salmon)
        mMedkitPaint.setColor(Color.argb((int) (a * 0.65f), 75, 15, 15));
        mMedkitStrokePaint.setColor(Color.argb((int) (a * 0.95f), 255, 65, 65));
        mMedkitPressedPaint.setColor(Color.argb((int) (a * 0.95f), 230, 30, 30));

        // Bandage (Teal / Cyan)
        mBandagePaint.setColor(Color.argb((int) (a * 0.65f), 15, 60, 55));
        mBandageStrokePaint.setColor(Color.argb((int) (a * 0.95f), 45, 215, 180));
        mBandagePressedPaint.setColor(Color.argb((int) (a * 0.95f), 20, 190, 155));

        // Q/E (Purple / Indigo)
        mQePaint.setColor(Color.argb((int) (a * 0.60f), 48, 25, 65));
        mQeStrokePaint.setColor(Color.argb((int) (a * 0.95f), 180, 105, 245));
        mQePressedPaint.setColor(Color.argb((int) (a * 0.95f), 160, 80, 230));

        // Weapons (Deep Charcoal / Amber Border)
        mWeaponPaint.setColor(Color.argb((int) (a * 0.55f), 24, 24, 28));
        mWeaponStrokePaint.setColor(Color.argb((int) (a * 0.85f), 240, 170, 40));
        mWeaponPressedPaint.setColor(Color.argb((int) (a * 0.90f), 220, 140, 20));

        // Detector (Dark Olive / Lime Border)
        mDetectorPaint.setColor(Color.argb((int) (a * 0.55f), 30, 55, 20));
        mDetectorStrokePaint.setColor(Color.argb((int) (a * 0.90f), 150, 230, 60));
        mDetectorPressedPaint.setColor(Color.argb((int) (a * 0.90f), 120, 200, 40));

        mTextPaint.setColor(Color.argb((int) (a * 0.95f), 255, 255, 255));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        initLayout(w, h);
    }

    public void setLookSensitivity(float sens) {
        this.mLookSensitivity = 1.6f * TouchMath.clamp(sens, 0.1f, 8f, 1f);
    }

    public void setControlsScale(float scale) {
        this.mButtonScale = Math.max(0.6f, Math.min(2.0f, scale));
        if (getWidth() > 0 && getHeight() > 0) {
            initLayout(getWidth(), getHeight());
            invalidate();
        }
    }

    public void setOverlayAlpha(float alpha) {
        this.mOverlayAlpha = Math.max(0.1f, Math.min(1.0f, alpha));
        updatePaints();
        invalidate();
    }

    public void reloadLayout() {
        if (getWidth() > 0 && getHeight() > 0) {
            initLayout(getWidth(), getHeight());
            invalidate();
        }
    }

    private void initLayout(int w, int h) {
        releaseAllInputs();
        mButtons.clear();
        if (w <= 0 || h <= 0) return;
        mSafeArea = new MobileUiPolicy.SafeArea(w, h, mInsetLeft, mInsetTop, mInsetRight, mInsetBottom);
        float dp = getResources().getDisplayMetrics().density;
        float chipW = Math.min(mSafeArea.width() * 0.19f, 112 * dp);
        float chipH = Math.min(mSafeArea.height() * 0.14f, 44 * dp);
        float chipX = mSafeArea.x(0.20f);
        float chipY = mSafeArea.top + chipH * 0.7f;
        mModeBounds.set(chipX - chipW / 2, chipY - chipH / 2, chipX + chipW / 2, chipY + chipH / 2);
        if (mMenuMode) {
            initMenuButtons(dp);
            mInitialized = true;
            return;
        }

        TouchLayoutConfig.LayoutData layout = TouchLayoutConfig.loadLayout(getContext(), mGameMode);

        mJoyBaseX = mSafeArea.x(layout.joyRelX);
        mJoyBaseY = mSafeArea.y(layout.joyRelY);
        mJoyThumbX = mJoyBaseX;
        mJoyThumbY = mJoyBaseY;
        mJoyRadius = mSafeArea.radius(mSafeArea.height() * layout.joyRelRadius * mButtonScale);
        mJoyBaseX = mSafeArea.fitX(mJoyBaseX, mJoyRadius);
        mJoyBaseY = mSafeArea.fitY(mJoyBaseY, mJoyRadius);
        mJoyThumbX = mJoyBaseX;
        mJoyThumbY = mJoyBaseY;
        mJoyDeadzone = layout.joyDeadzone;
        mJoyHomeX = mJoyBaseX; mJoyHomeY = mJoyBaseY;
        mJoyOpacity = layout.joyOpacity;
        mFloatingJoystick = layout.floatingJoystick;
        mInvertLookY = layout.invertLookY;
        mHaptics = layout.haptics;

        // 1. Right Side Primary Action Buttons (LMB and RMB)
        addButtonFromConfig(layout, "lmb_main", "FIRE", true);
        addButtonFromConfig(layout, "rmb_main", "AIM", false);

        // 2. Additional Left-Hand LMB (Above movement joystick for dual-thumb / claw firing & clicking)
        addButtonFromConfig(layout, "lmb_left", "LMB", true);

        // 3. Gameplay Buttons (Right Side)
        addButtonFromConfig(layout, "r", "RELOAD", KeyEvent.KEYCODE_R, TYPE_DEFAULT);
        addButtonFromConfig(layout, "f", "USE", KeyEvent.KEYCODE_F, TYPE_DEFAULT);
        // Смена типа патронов (wpn_next) и переключение подствола (wpn_func).
        // В ванильном SoC это клавиши Y и V; движок также прописывает их как
        // fallback-б bindings, так что кнопки работают даже если в user.ltx нет биндов.
        addButtonFromConfig(layout, "ammo", "AMMO", KeyEvent.KEYCODE_Y, TYPE_WEAPON);
        addButtonFromConfig(layout, "gl", "GL", KeyEvent.KEYCODE_V, TYPE_WEAPON);
        addButtonFromConfig(layout, "jump", "JUMP", KeyEvent.KEYCODE_SPACE, TYPE_DEFAULT);
        addButtonFromConfig(layout, "crouch", "CROUCH", KeyEvent.KEYCODE_CTRL_LEFT, TYPE_DEFAULT);
        addButtonFromConfig(layout, "shift", "WALK", KeyEvent.KEYCODE_SHIFT_LEFT, TYPE_DEFAULT);
        addButtonFromConfig(layout, "sprint", "SPRINT", KeyEvent.KEYCODE_X, TYPE_DEFAULT);

        // 4. Q and E (Camera Turn / Lean)
        addButtonFromConfig(layout, "q", "Q", KeyEvent.KEYCODE_Q, TYPE_QE);
        addButtonFromConfig(layout, "e", "E", KeyEvent.KEYCODE_E, TYPE_QE);

        // 5. Quick Medical Items (Medkit & Bandage)
        addButtonFromConfig(layout, "medkit", "AID KIT", KeyEvent.KEYCODE_LEFT_BRACKET, TYPE_MEDKIT);
        addButtonFromConfig(layout, "bandage", "BAND", KeyEvent.KEYCODE_RIGHT_BRACKET, TYPE_BANDAGE);

        // 6. Weapon Selection 1-6 (Bottom Center)
        addButtonFromConfig(layout, "wpn_1", "1", KeyEvent.KEYCODE_1, TYPE_WEAPON);
        addButtonFromConfig(layout, "wpn_2", "2", KeyEvent.KEYCODE_2, TYPE_WEAPON);
        addButtonFromConfig(layout, "wpn_3", "3", KeyEvent.KEYCODE_3, TYPE_WEAPON);
        addButtonFromConfig(layout, "wpn_4", "4", KeyEvent.KEYCODE_4, TYPE_WEAPON);
        addButtonFromConfig(layout, "wpn_5", "5", KeyEvent.KEYCODE_5, TYPE_WEAPON);
        addButtonFromConfig(layout, "wpn_6", "6", KeyEvent.KEYCODE_6, TYPE_WEAPON);

        // 7. Top Bar System / UI Buttons
        addButtonFromConfig(layout, "esc", "PAUSE", KeyEvent.KEYCODE_ESCAPE, TYPE_DEFAULT);
        addButtonFromConfig(layout, "inv", "INV", KeyEvent.KEYCODE_I, TYPE_DEFAULT);
        addButtonFromConfig(layout, "pda", "PDA", KeyEvent.KEYCODE_P, TYPE_DEFAULT);
        addButtonFromConfig(layout, "torch", "TORCH", KeyEvent.KEYCODE_L, TYPE_DEFAULT);
        addButtonFromConfig(layout, "zoom_in", "ZOOM +", KeyEvent.KEYCODE_NUMPAD_ADD, TYPE_DEFAULT);
        addButtonFromConfig(layout, "zoom_out", "ZOOM -", KeyEvent.KEYCODE_NUMPAD_SUBTRACT, TYPE_DEFAULT);
        addButtonFromConfig(layout, "map", "MAP", KeyEvent.KEYCODE_M, TYPE_DEFAULT);
        addButtonFromConfig(layout, "contacts", "CONTACTS", KeyEvent.KEYCODE_H, TYPE_DEFAULT);
        addButtonFromConfig(layout, "night", "NIGHT", KeyEvent.KEYCODE_N, TYPE_DEFAULT);
        // Детектор артефактов (show_detector, клавиша O) — только CoP/CS.
        if (mDetectorEnabled) {
            addButtonFromConfig(layout, "detector", "DETECT", KeyEvent.KEYCODE_O, TYPE_DETECTOR);
        }
        addButtonFromConfig(layout, "qsave", "QSAVE", KeyEvent.KEYCODE_F6, TYPE_DEFAULT);
        addButtonFromConfig(layout, "qload", "QLOAD", KeyEvent.KEYCODE_F7, TYPE_DEFAULT);

        mInitialized = true;
    }

    private void initMenuButtons(float dp) {
        TouchLayoutConfig.LayoutData layout = TouchLayoutConfig.loadLayout(getContext(), mGameMode);
        addButtonFromConfig(layout, "menu_back", "BACK", KeyEvent.KEYCODE_ESCAPE, TYPE_DEFAULT);
        addButtonFromConfig(layout, "menu_inv", "INV", KeyEvent.KEYCODE_I, TYPE_DEFAULT);
        addButtonFromConfig(layout, "menu_pda", "PDA", KeyEvent.KEYCODE_P, TYPE_DEFAULT);
        addButtonFromConfig(layout, "menu_alt", "ALT", false);
        addButtonFromConfig(layout, "menu_select", "SELECT", true);
        addButtonFromConfig(layout, "menu_scroll_up", "UP", KeyEvent.KEYCODE_UNKNOWN, TYPE_DEFAULT);
        addButtonFromConfig(layout, "menu_scroll_down", "DOWN", KeyEvent.KEYCODE_UNKNOWN, TYPE_DEFAULT);
        addButtonFromConfig(layout, "menu_accept", "OK", KeyEvent.KEYCODE_ENTER, TYPE_DEFAULT);
    }

    private void addButtonFromConfig(TouchLayoutConfig.LayoutData layout, String id, String label, boolean isLeft) {
        TouchLayoutConfig.ButtonPos pos = layout.buttons.get(id);
        if (pos == null || !pos.enabled) return;
        float r = mSafeArea.radius(pos.radius() * mSafeArea.height() * mButtonScale);
        float x = mSafeArea.fitX(mSafeArea.x(pos.relX), r);
        float y = mSafeArea.fitY(mSafeArea.y(pos.relY), r);
        TouchButton button = new TouchButton(id, label, isLeft, x, y, r);
        button.opacity = pos.opacity;
        mButtons.add(button);
    }

    private void addButtonFromConfig(TouchLayoutConfig.LayoutData layout, String id, String label, int keyCode, int type) {
        TouchLayoutConfig.ButtonPos pos = layout.buttons.get(id);
        if (pos == null || !pos.enabled) return;
        float r = mSafeArea.radius(pos.radius() * mSafeArea.height() * mButtonScale);
        float x = mSafeArea.fitX(mSafeArea.x(pos.relX), r);
        float y = mSafeArea.fitY(mSafeArea.y(pos.relY), r);
        TouchButton button = new TouchButton(id, label, keyCode, x, y, r, type);
        button.opacity = pos.opacity;
        mButtons.add(button);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!mInputEnabled || !mInitialized) return true;
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) releaseAllInputs();
        int actionIndex = event.getActionIndex();

        switch (action) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                int pointerId = event.getPointerId(actionIndex);
                float x = event.getX(actionIndex);
                float y = event.getY(actionIndex);

                // The persistent mode switch takes priority over virtual controls.
                if (mModeBounds.contains(x, y) && mModePointerId == -1) {
                    mModePointerId = pointerId;
                    invalidate();
                    break;
                }
                // 1. Check Buttons first
                boolean hitButton = false;
                for (int i = mButtons.size() - 1; i >= 0; --i) {
                    TouchButton btn = mButtons.get(i);
                    if (btn.contains(x, y) && btn.pointerId == -1) {
                        btn.isPressed = true;
                        btn.pointerId = pointerId;
                        try {
                            if (mHaptics) performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                        } catch (Exception ignored) {}
                        sendButtonEvent(btn, true);
                        hitButton = true;
                        break;
                    }
                }
                if (hitButton) {
                    invalidate();
                    break;
                }

                // 2. Check Joystick area (Near joystick base)
                float joyDist = (float) Math.hypot(x - mJoyBaseX, y - mJoyBaseY);
                boolean onMovementSide = mJoyHomeX < mSafeArea.x(.5f) ? x < mSafeArea.x(.40f) : x > mSafeArea.x(.60f);
                boolean floatingHit = mFloatingJoystick && onMovementSide && y > mSafeArea.y(.40f);
                if (!mMenuMode && (joyDist <= mJoyRadius * 1.25f || floatingHit) && mJoyPointerId == -1) {
                    mJoyTouchOffsetX = 0; mJoyTouchOffsetY = 0;
                    if (mFloatingJoystick) {
                        mJoyBaseX = mSafeArea.fitX(x, mJoyRadius);
                        mJoyBaseY = mSafeArea.fitY(y, mJoyRadius);
                        mJoyTouchOffsetX = x - mJoyBaseX;
                        mJoyTouchOffsetY = y - mJoyBaseY;
                    }
                    mJoyPointerId = pointerId;
                    mJoyActive = true;
                    updateJoystick(x, y);
                    invalidate();
                    break;
                }

                // 3. Any touch not on a button or joystick is trackpad / camera look
                if (mLookPointerId == -1) {
                    mLookPointerId = pointerId;
                    mLastLookX = x;
                    mLastLookY = y;
                    mLookMotion.reset();
                    if (mMenuMode) mMenuGesture.begin(x, y, event.getEventTime(), 10f * getResources().getDisplayMetrics().density);
                    break;
                }
                break;
            }

            case MotionEvent.ACTION_MOVE: {
                boolean redrawHud = false;
                final float dragMargin = 28.0f * getResources().getDisplayMetrics().density;
                for (int i = 0; i < event.getPointerCount(); i++) {
                    int pId = event.getPointerId(i);
                    float x = event.getX(i);
                    float y = event.getY(i);

                    // Update joystick
                    if (pId == mJoyPointerId) {
                        float oldX = mJoyThumbX, oldY = mJoyThumbY;
                        updateJoystick(x, y);
                        redrawHud |= oldX != mJoyThumbX || oldY != mJoyThumbY;
                    }

                    // Update camera look / relative mouse motion
                    if (pId == mLookPointerId) {
                        // Suppress tiny menu tap jitter until a deliberate drag.
                        if (mMenuMode && !mMenuGesture.move(x, y)) continue;
                        float scale = mLookSensitivity * 720f / Math.max(1, getHeight());
                        mLookMotion.add((x - mLastLookX) * scale, (y - mLastLookY) * scale * (!mMenuMode && mInvertLookY ? -1f : 1f));
                        mLastLookX = x;
                        mLastLookY = y;
                        int dx = mLookMotion.takeX();
                        int dy = mLookMotion.takeY();
                        if (dx != 0 || dy != 0) {
                            SDLActivity.onNativeMouse(mCurrentMouseButtonState, MotionEvent.ACTION_MOVE, dx, dy, true);
                        }
                    }

                    // Update button dragging (with margin slop so holding while moving doesn't accidentally cancel)
                    for (TouchButton btn : mButtons) {
                        if (btn.pointerId == pId) {
                            if (!btn.containsWithMargin(x, y, dragMargin)) {
                                btn.isPressed = false;
                                btn.pointerId = -1;
                                sendButtonEvent(btn, false);
                                redrawHud = true;
                            }
                        }
                    }
                }
                // Camera-only input does not change the HUD; avoid needless GPU composition.
                if (redrawHud) postInvalidateOnAnimation();
                break;
            }

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP: {
                int pointerId = event.getPointerId(actionIndex);

                if (pointerId == mModePointerId) {
                    mModePointerId = -1;
                    if (mModeBounds.contains(event.getX(actionIndex), event.getY(actionIndex))) {
                        setMenuMode(!mMenuMode);
                    }
                    invalidate();
                    break;
                }
                // Release Joystick
                if (pointerId == mJoyPointerId) {
                    mJoyPointerId = -1;
                    mJoyActive = false;
                    mJoyBaseX = mJoyHomeX; mJoyBaseY = mJoyHomeY;
                    mJoyThumbX = mJoyBaseX;
                    mJoyThumbY = mJoyBaseY;
                    resetJoystickKeys();
                    invalidate();
                }

                // Release Look
                if (pointerId == mLookPointerId) {
                    if (mMenuMode && mCurrentMouseButtonState == 0 && mMenuGesture.isTap(event.getX(actionIndex), event.getY(actionIndex), event.getEventTime())) {
                        SDLActivity.onNativeMouse(MotionEvent.BUTTON_PRIMARY, MotionEvent.ACTION_DOWN, 0, 0, true);
                        SDLActivity.onNativeMouse(0, MotionEvent.ACTION_UP, 0, 0, true);
                    }
                    mLookPointerId = -1;
                    mLookMotion.reset();
                    mMenuGesture.reset();
                }

                // Release Buttons
                for (TouchButton btn : mButtons) {
                    if (btn.pointerId == pointerId) {
                        btn.isPressed = false;
                        btn.pointerId = -1;
                        sendButtonEvent(btn, false);
                        invalidate();
                    }
                }
                break;
            }

            case MotionEvent.ACTION_CANCEL: {
                releaseAllInputs();
                break;
            }
        }

        return true;
    }

    public void releaseAllInputs() {
        mJoyPointerId = -1;
        mJoyTouchOffsetX = 0; mJoyTouchOffsetY = 0;
        mLookPointerId = -1;
        mModePointerId = -1;
        mMenuGesture.reset();
        mJoyActive = false;
        mJoyBaseX = mJoyHomeX; mJoyBaseY = mJoyHomeY;
        mJoyThumbX = mJoyBaseX;
        mJoyThumbY = mJoyBaseY;
        mLookMotion.reset();
        resetJoystickKeys();
        for (TouchButton button : mButtons) {
            boolean held = button.isPressed;
            button.isPressed = false;
            button.pointerId = -1;
            if (held) sendButtonEvent(button, false);
        }
        invalidate();
    }

    @Override
    protected void onDetachedFromWindow() {
        setInputEnabled(false);
        super.onDetachedFromWindow();
    }

    private void updateJoystick(float x, float y) {
        float dx = x - mJoyBaseX - mJoyTouchOffsetX;
        float dy = y - mJoyBaseY - mJoyTouchOffsetY;
        float dist = (float) Math.hypot(dx, dy);

        if (dist > mJoyRadius) {
            dx = (dx / dist) * mJoyRadius;
            dy = (dy / dist) * mJoyRadius;
        }

        mJoyThumbX = mJoyBaseX + dx;
        mJoyThumbY = mJoyBaseY + dy;

        // Deadzone threshold
        float radius = Math.max(1f, mJoyRadius);
        boolean w = TouchMath.direction(-dy / radius, mJoyDeadzone, mKeyW);
        boolean s = TouchMath.direction(dy / radius, mJoyDeadzone, mKeyS);
        boolean a = TouchMath.direction(-dx / radius, mJoyDeadzone, mKeyA);
        boolean d = TouchMath.direction(dx / radius, mJoyDeadzone, mKeyD);

        updateKey(KeyEvent.KEYCODE_W, w, mKeyW); mKeyW = w;
        updateKey(KeyEvent.KEYCODE_S, s, mKeyS); mKeyS = s;
        updateKey(KeyEvent.KEYCODE_A, a, mKeyA); mKeyA = a;
        updateKey(KeyEvent.KEYCODE_D, d, mKeyD); mKeyD = d;
    }

    private void resetJoystickKeys() {
        if (mKeyW) { SDLActivity.onNativeKeyUp(KeyEvent.KEYCODE_W); mKeyW = false; }
        if (mKeyS) { SDLActivity.onNativeKeyUp(KeyEvent.KEYCODE_S); mKeyS = false; }
        if (mKeyA) { SDLActivity.onNativeKeyUp(KeyEvent.KEYCODE_A); mKeyA = false; }
        if (mKeyD) { SDLActivity.onNativeKeyUp(KeyEvent.KEYCODE_D); mKeyD = false; }
    }

    private void updateKey(int keyCode, boolean target, boolean current) {
        if (target != current) {
            if (target) {
                SDLActivity.onNativeKeyDown(keyCode);
            } else {
                SDLActivity.onNativeKeyUp(keyCode);
            }
        }
    }

    private void sendButtonEvent(TouchButton btn, boolean pressed) {
        if ("menu_scroll_up".equals(btn.id) || "menu_scroll_down".equals(btn.id)) {
            if (pressed) SDLActivity.onNativeMouse(0, MotionEvent.ACTION_SCROLL, 0f,
                    "menu_scroll_up".equals(btn.id) ? 1f : -1f, false);
            return;
        }
        if (btn.isMouseLeft || btn.isMouseRight) {
            int mask = btn.isMouseLeft ? MotionEvent.BUTTON_PRIMARY : MotionEvent.BUTTON_SECONDARY;
            boolean held = false;
            for (TouchButton b : mButtons) {
                if (b.isPressed && (btn.isMouseLeft ? b.isMouseLeft : b.isMouseRight)) {
                    held = true;
                    break;
                }
            }
            int next = TouchMath.updateMask(mCurrentMouseButtonState, mask, held);
            if (next != mCurrentMouseButtonState) {
                mCurrentMouseButtonState = next;
                SDLActivity.onNativeMouse(next, held ? MotionEvent.ACTION_DOWN : MotionEvent.ACTION_UP, 0, 0, true);
            }
        } else {
            if (pressed) {
                SDLActivity.onNativeKeyDown(btn.keyCode);
                if ("qsave".equals(btn.id)) {
                    SDLActivity.onNativeKeyDown(KeyEvent.KEYCODE_F5);
                } else if ("qload".equals(btn.id)) {
                    SDLActivity.onNativeKeyDown(KeyEvent.KEYCODE_F9);
                }
            } else {
                SDLActivity.onNativeKeyUp(btn.keyCode);
                if ("qsave".equals(btn.id)) {
                    SDLActivity.onNativeKeyUp(KeyEvent.KEYCODE_F5);
                } else if ("qload".equals(btn.id)) {
                    SDLActivity.onNativeKeyUp(KeyEvent.KEYCODE_F9);
                }
            }
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!mInitialized) return;

        // 1. Draw Movement Joystick only in gameplay mode.
        if (!mMenuMode) {
            int baseAlpha = mBasePaint.getAlpha(), thumbAlpha = mThumbPaint.getAlpha(), dotAlpha = mThumbDotPaint.getAlpha();
            mBasePaint.setAlpha(Math.round(baseAlpha * mJoyOpacity));
            mThumbPaint.setAlpha(Math.round(thumbAlpha * mJoyOpacity));
            mThumbDotPaint.setAlpha(Math.round(dotAlpha * mJoyOpacity));
            canvas.drawCircle(mJoyBaseX, mJoyBaseY, mJoyRadius, mBasePaint);
            canvas.drawCircle(mJoyThumbX, mJoyThumbY, mJoyRadius * 0.45f, mThumbPaint);
            canvas.drawCircle(mJoyThumbX, mJoyThumbY, mJoyRadius * 0.15f, mThumbDotPaint);
            mBasePaint.setAlpha(baseAlpha); mThumbPaint.setAlpha(thumbAlpha); mThumbDotPaint.setAlpha(dotAlpha);
        }

        // 2. Draw Touch Buttons
        for (TouchButton btn : mButtons) {
            float cornerRadius = btn.bounds.width() * 0.28f;

            Paint fillPaint;
            Paint strokePaint;

            switch (btn.buttonType) {
                case TYPE_LMB:
                    fillPaint = btn.isPressed ? mLkmPressedPaint : mLkmPaint;
                    strokePaint = mLkmStrokePaint;
                    break;
                case TYPE_RMB:
                    fillPaint = btn.isPressed ? mPkmPressedPaint : mPkmPaint;
                    strokePaint = mPkmStrokePaint;
                    break;
                case TYPE_MEDKIT:
                    fillPaint = btn.isPressed ? mMedkitPressedPaint : mMedkitPaint;
                    strokePaint = mMedkitStrokePaint;
                    break;
                case TYPE_BANDAGE:
                    fillPaint = btn.isPressed ? mBandagePressedPaint : mBandagePaint;
                    strokePaint = mBandageStrokePaint;
                    break;
                case TYPE_QE:
                    fillPaint = btn.isPressed ? mQePressedPaint : mQePaint;
                    strokePaint = mQeStrokePaint;
                    break;
                case TYPE_WEAPON:
                    fillPaint = btn.isPressed ? mWeaponPressedPaint : mWeaponPaint;
                    strokePaint = mWeaponStrokePaint;
                    break;
                case TYPE_DETECTOR:
                    fillPaint = btn.isPressed ? mDetectorPressedPaint : mDetectorPaint;
                    strokePaint = mDetectorStrokePaint;
                    break;
                default:
                    fillPaint = btn.isPressed ? mButtonPressedPaint : mButtonPaint;
                    strokePaint = mButtonStrokePaint;
                    break;
            }

            int fillAlpha = fillPaint.getAlpha(), strokeAlpha = strokePaint.getAlpha(), textAlpha = mTextPaint.getAlpha();
            float opacity = btn.isPressed ? 1f : btn.opacity;
            fillPaint.setAlpha(Math.round(fillAlpha * opacity));
            strokePaint.setAlpha(Math.round(strokeAlpha * opacity));
            mTextPaint.setAlpha(Math.round(textAlpha * opacity));
            // Fill
            canvas.drawRoundRect(btn.bounds, cornerRadius, cornerRadius, fillPaint);
            // Stroke
            canvas.drawRoundRect(btn.bounds, cornerRadius, cornerRadius, strokePaint);

            // Text Label
            float fontSize = btn.bounds.height() * (btn.label.length() > 6 ? 0.22f : (btn.label.length() > 4 ? 0.26f : (btn.label.length() > 2 ? 0.32f : 0.40f)));
            mTextPaint.setTextSize(fontSize);
            float measured = mTextPaint.measureText(btn.label);
            mTextPaint.setTextSize(MobileUiPolicy.fitText(fontSize, measured, btn.bounds.width() * 0.85f));

            float textY = btn.bounds.centerY() - ((mTextPaint.descent() + mTextPaint.ascent()) / 2);
            canvas.drawText(btn.label, btn.bounds.centerX(), textY, mTextPaint);
            fillPaint.setAlpha(fillAlpha); strokePaint.setAlpha(strokeAlpha); mTextPaint.setAlpha(textAlpha);
        }
        // Draw above virtual controls so this escape route is always visible.
        float round = mModeBounds.height() * 0.22f;
        canvas.drawRoundRect(mModeBounds, round, round, mModePaint);
        mModeText.setTextSize(mModeBounds.height() * 0.36f);
        String label = mMenuMode ? "PLAY" : "MENU";
        mModeText.setTextSize(MobileUiPolicy.fitText(mModeText.getTextSize(), mModeText.measureText(label), mModeBounds.width() * 0.85f));
        canvas.drawText(label, mModeBounds.centerX(), mModeBounds.centerY() - (mModeText.ascent() + mModeText.descent()) / 2f, mModeText);
    }
}
