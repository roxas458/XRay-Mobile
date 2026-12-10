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
            return TouchMath.insideCircle(x, y, cx, cy, radius);
        }

        public boolean containsWithMargin(float x, float y, float margin) {
            return TouchMath.insideCircle(x, y, cx, cy, radius + Math.max(0f, margin));
        }
    }

    private final TouchHudSkin mSkin = new TouchHudSkin();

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
    private final MobileUiPolicy.DialogWheel mDialogWheel = new MobileUiPolicy.DialogWheel();
    private int mSecondDialogPointerId = -1;
    private boolean mDialogDrag;
    private boolean mDirectGesture;
    private final DirectTouchPolishPolicy.ListScroll mDirectListScroll = new DirectTouchPolishPolicy.ListScroll();
    private final Paint mDirectFeedbackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float mDirectAnchorX, mDirectAnchorY, mFeedbackX, mFeedbackY;
    private long mFeedbackReleasedAt = -1L;
    private boolean mFeedbackHeld;
    private boolean mDirectBridgeAvailable = true;
    private int mDirectContext;
    private static native boolean nativeDirectTouch(int context, int action, float x, float y);
    private final RectF mModeBounds = new RectF();
    private final Paint mModePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mModeText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private MobileUiPolicy.SafeArea mSafeArea = new MobileUiPolicy.SafeArea(1, 1, 0, 0, 0, 0);
    private int mInsetLeft, mInsetTop, mInsetRight, mInsetBottom;
    private boolean mMenuMode;
    private boolean mNativeMobileExperience;
    private int mNativeContext = TouchMath.CONTEXT_GAME;
    private int mReportedContext = TouchMath.CONTEXT_GAME;
    private int mModePointerId = -1;

    // Mouse button bitmask currently active
    private int mCurrentMouseButtonState = 0;

    private final List<TouchButton> mButtons = new ArrayList<>();
    private boolean mInitialized = false;

    private float mButtonScale = 1.0f;
    private float mOverlayAlpha = 0.6f;

    // Artifact detector button (CoP/Clear Sky only — SoC has no detector slot).
    private boolean mDetectorEnabled = false;

    private final Runnable mStartDialogHold = () -> {
        if (!mInputEnabled || !mInitialized || !itemDialogGestures() || mLookPointerId == -1
                || mSecondDialogPointerId != -1 || mCurrentMouseButtonState != 0) return;
        if (mDirectGesture) {
            mDialogDrag = sendDirect(DirectTouchPolicy.PRESS, mLastLookX, mLastLookY);
            if (mDialogDrag) {
                directHaptic(HapticFeedbackConstants.LONG_PRESS);
                postInvalidateOnAnimation();
            } else cancelDirectGesture();
            return;
        }
        mDialogDrag = true;
        mCurrentMouseButtonState = MotionEvent.BUTTON_PRIMARY;
        SDLActivity.onNativeMouse(mCurrentMouseButtonState, MotionEvent.ACTION_DOWN, 0, 0, true);
    };

    /** Manual escape route stays available even if a mod does not report its UI. */
    public void setMenuMode(boolean menu) {
        if (mMenuMode == menu) return;
        mMenuMode = menu;
        reloadLayout();
    }

    public void setNativeContext(int context) {
        mReportedContext = TouchMath.context(context);
        int next = TouchMath.effectiveContext(mReportedContext, mNativeMobileExperience);
        boolean changed = next != mNativeContext;
        mNativeContext = next;
        boolean menu = next != TouchMath.CONTEXT_GAME;
        if (mMenuMode != menu) setMenuMode(menu);
        else if (changed) reloadLayout();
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

        mModeText.setTextAlign(Paint.Align.CENTER);
        mModeText.setTypeface(Typeface.DEFAULT_BOLD);
        mModeText.setColor(Color.WHITE);
        mModePaint.setColor(Color.argb(230, 29, 34, 30));

    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        initLayout(w, h);
    }

    public void setNativeMobileExperience(boolean enabled) {
        if (mNativeMobileExperience == enabled) return;
        mNativeMobileExperience = enabled;
        mSkin.setNativeMobileExperience(enabled);
        mNativeContext = TouchMath.effectiveContext(mReportedContext, enabled);
        reloadLayout();
    }

    public void setLookSensitivity(float sens) {
        this.mLookSensitivity = 1.6f * TouchMath.clamp(sens, 0.1f, 8f, 1f);
    }

    public void setControlsScale(float scale) {
        this.mButtonScale = TouchMath.clamp(scale, 0.6f, 2.0f, 1.0f);
        if (getWidth() > 0 && getHeight() > 0) {
            initLayout(getWidth(), getHeight());
            invalidate();
        }
    }

    public void setOverlayAlpha(float alpha) {
        this.mOverlayAlpha = TouchMath.clamp(alpha, 0.1f, 1.0f, 0.6f);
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
        float chipW = Math.min(mSafeArea.width() * 0.19f, (mNativeMobileExperience ? 128 : 112) * dp);
        float chipH = Math.min(mSafeArea.height() * 0.14f, 44 * dp);
        float chipX = mSafeArea.fitX(mSafeArea.x(mNativeMobileExperience ? 0.50f : 0.20f), chipW / 2f);
        float chipY = mSafeArea.top + chipH * 0.7f;
        mModeBounds.set(chipX - chipW / 2, chipY - chipH / 2, chipX + chipW / 2, chipY + chipH / 2);
        TouchLayoutConfig.LayoutData layout = TouchLayoutConfig.loadLayout(getContext(), mGameMode);
        mHaptics = layout.haptics;
        if (mMenuMode) {
            initMenuButtons(layout);
            if (itemDialogGestures()) adaptDialogControls();
            mInitialized = true;
            return;
        }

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

        if (mNativeMobileExperience) adaptGameplayControls();
        mInitialized = true;
    }

    private MobileResponsivePolicy.Rect modeRegion() {
        return new MobileResponsivePolicy.Rect(mModeBounds.left, mModeBounds.top,
                mModeBounds.right, mModeBounds.bottom);
    }

    private void adaptGameplayControls() {
        MobileResponsivePolicy.Rect[] stock = MobileResponsivePolicy.gameplayRegions(mSafeArea);
        float[] joy = MobileResponsivePolicy.nearest(mSafeArea, mJoyHomeX, mJoyHomeY, mJoyRadius, stock);
        mJoyHomeX = mJoyBaseX = mJoyThumbX = joy[0];
        mJoyHomeY = mJoyBaseY = mJoyThumbY = joy[1];
        // Preserve already valid buttons; avoid HUD, mode switch, joystick and other controls
        // when relocating a conflicting one. Saved layouts are never rewritten.
        for (TouchButton button : mButtons) {
            MobileResponsivePolicy.Rect[] reserved = new MobileResponsivePolicy.Rect[]{stock[0], stock[1], modeRegion()};
            if (MobileResponsivePolicy.free(button.cx, button.cy, button.radius, reserved)) continue;
            java.util.ArrayList<MobileResponsivePolicy.Rect> occupied = new java.util.ArrayList<>();
            java.util.Collections.addAll(occupied, reserved);
            occupied.add(new MobileResponsivePolicy.Rect(mJoyHomeX - mJoyRadius, mJoyHomeY - mJoyRadius,
                    mJoyHomeX + mJoyRadius, mJoyHomeY + mJoyRadius));
            for (TouchButton other : mButtons) {
                if (other != button) occupied.add(new MobileResponsivePolicy.Rect(
                        other.bounds.left, other.bounds.top, other.bounds.right, other.bounds.bottom));
            }
            float[] point = MobileResponsivePolicy.nearest(mSafeArea, button.cx, button.cy, button.radius,
                    occupied.toArray(new MobileResponsivePolicy.Rect[0]));
            button.setCenter(point[0], point[1]);
        }
    }

    private void adaptDialogControls() {
        // Smaller controls leave more original inventory/PDA content exposed.
        // Keep configured vertical positions and use the same hit radius as the drawn circle.
        for (TouchButton button : mButtons) {
            button.radius = MobileResponsivePolicy.dialogRadius(mSafeArea, button.radius);
            button.setCenter(mSafeArea.fitX(button.cx, button.radius),
                    mSafeArea.fitY(button.cy, button.radius));
        }
    }

    private void initMenuButtons(TouchLayoutConfig.LayoutData layout) {
        addButtonFromConfig(layout, "menu_back", "BACK", KeyEvent.KEYCODE_ESCAPE, TYPE_DEFAULT);
        if (mNativeContext != TouchMath.CONTEXT_MAIN_MENU) {
            addButtonFromConfig(layout, "menu_inv", "INV", KeyEvent.KEYCODE_I, TYPE_DEFAULT);
            addButtonFromConfig(layout, "menu_pda", "PDA", KeyEvent.KEYCODE_P, TYPE_DEFAULT);
            addButtonFromConfig(layout, "menu_alt", "ALT", false);
        }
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

    private boolean directTouchEnabled() {
        return mNativeMobileExperience && mMenuMode && mNativeContext != TouchMath.CONTEXT_GAME
                && mDirectBridgeAvailable;
    }

    private boolean sendDirect(int action, float x, float y) {
        try {
            return nativeDirectTouch(mDirectContext, action,
                    DirectTouchPolicy.normalize(x, getWidth()), DirectTouchPolicy.normalize(y, getHeight()));
        } catch (UnsatisfiedLinkError error) {
            mDirectBridgeAvailable = false;
            return false;
        }
    }

    private void directHaptic(int type) {
        if (!mHaptics || !mNativeMobileExperience) return;
        performHapticFeedback(type);
    }

    private void touchFeedback(float x, float y, boolean held) {
        mFeedbackX = x; mFeedbackY = y;
        mFeedbackHeld = held;
        mFeedbackReleasedAt = held ? -1L : android.os.SystemClock.uptimeMillis();
        postInvalidateOnAnimation();
    }

    private void clearDirectFeedback() {
        mFeedbackHeld = false;
        mFeedbackReleasedAt = -1L;
        postInvalidateOnAnimation();
    }

    private void cancelDirectGesture() {
        if (!mDirectGesture) return;
        sendDirect(DirectTouchPolicy.CANCEL, mLastLookX, mLastLookY);
        mDirectGesture = false;
        mDialogDrag = false;
        mLookPointerId = -1;
        mSecondDialogPointerId = -1;
        mDialogWheel.reset();
        mDirectListScroll.reset();
        mMenuGesture.reset();
        clearDirectFeedback();
        removeCallbacks(mStartDialogHold);
    }

    private boolean itemDialogGestures() {
        return mNativeMobileExperience && mMenuMode && TouchMath.isItemDialog(mNativeContext);
    }

    private float dialogWheelValue(float x1, float y1, float x2, float y2) {
        return mNativeContext == TouchMath.CONTEXT_PDA
                ? (float) Math.hypot(x1 - x2, y1 - y2) : (y1 + y2) * 0.5f;
    }

    private void endDialogDrag() {
        if (!mDialogDrag) return;
        mDialogDrag = false;
        for (TouchButton button : mButtons) {
            if (button.isMouseLeft && button.isPressed) return;
        }
        if ((mCurrentMouseButtonState & MotionEvent.BUTTON_PRIMARY) != 0) {
            mCurrentMouseButtonState &= ~MotionEvent.BUTTON_PRIMARY;
            SDLActivity.onNativeMouse(mCurrentMouseButtonState, MotionEvent.ACTION_UP, 0, 0, true);
        }
    }

    // MOVE must include every pointer we still own. A lost pointer must not
    // leave a virtual key, drag or long-press held until the next ACTION_DOWN.
    private boolean hasLostPointer(MotionEvent event) {
        if ((mJoyPointerId != -1 && event.findPointerIndex(mJoyPointerId) < 0)
                || (mLookPointerId != -1 && event.findPointerIndex(mLookPointerId) < 0)
                || (mSecondDialogPointerId != -1 && event.findPointerIndex(mSecondDialogPointerId) < 0)
                || (mModePointerId != -1 && event.findPointerIndex(mModePointerId) < 0)) return true;
        for (TouchButton button : mButtons) {
            if (button.pointerId != -1 && event.findPointerIndex(button.pointerId) < 0) return true;
        }
        return false;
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
                    cancelDirectGesture();
                    mModePointerId = pointerId;
                    invalidate();
                    break;
                }
                // 1. Check Buttons first
                TouchButton closest = null;
                float bestDistance = Float.POSITIVE_INFINITY;
                for (int i = mButtons.size() - 1; i >= 0; --i) {
                    TouchButton btn = mButtons.get(i);
                    if (!btn.contains(x, y)) continue;
                    float distance = TouchMath.distanceSquared(x, y, btn.cx, btn.cy);
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        closest = btn;
                    }
                }
                if (closest != null) {
                    // A second finger on a held control must not become a camera drag.
                    if (closest.pointerId != -1) break;
                    closest.isPressed = true;
                    closest.pointerId = pointerId;
                    try {
                        if (mHaptics) performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                    } catch (Exception ignored) {}
                    cancelDirectGesture();
                    removeCallbacks(mStartDialogHold);
                    sendButtonEvent(closest, true);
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

                // Two free fingers: inventory scrolling or PDA pinch-to-wheel.
                if (itemDialogGestures() && mLookPointerId != -1 && mSecondDialogPointerId == -1
                        && !mDialogDrag && mCurrentMouseButtonState == 0) {
                    int first = event.findPointerIndex(mLookPointerId);
                    if (first >= 0) {
                        removeCallbacks(mStartDialogHold);
                        mMenuGesture.reset();
                        mDirectListScroll.reset();
                        clearDirectFeedback();
                        mLookMotion.reset();
                        mSecondDialogPointerId = pointerId;
                        mDialogWheel.begin(dialogWheelValue(event.getX(first), event.getY(first), x, y));
                        break;
                    }
                }
                // 3. Any touch not on a button or joystick is trackpad / camera look
                if (mLookPointerId == -1) {
                    mLookPointerId = pointerId;
                    mLastLookX = x;
                    mLastLookY = y;
                    mLookMotion.reset();
                    if (directTouchEnabled() && mCurrentMouseButtonState == 0) {
                        mDirectContext = mNativeContext;
                        mDirectGesture = sendDirect(DirectTouchPolicy.BEGIN, x, y);
                        if (mDirectGesture) {
                            mDirectAnchorX = x; mDirectAnchorY = y;
                            mDirectListScroll.begin(x, y);
                            touchFeedback(x, y, true);
                        }
                    }
                    if (mMenuMode) mMenuGesture.begin(x, y, event.getEventTime(), 10f * getResources().getDisplayMetrics().density);
                    if (itemDialogGestures() && mCurrentMouseButtonState == 0) {
                        postDelayed(mStartDialogHold, 400);
                    }
                    break;
                }
                break;
            }

            case MotionEvent.ACTION_MOVE: {
                if (hasLostPointer(event)) {
                    releaseAllInputs();
                    return true;
                }
                boolean redrawHud = false;
                final float dragMargin = 28.0f * getResources().getDisplayMetrics().density;
                if (mSecondDialogPointerId != -1) {
                    int first = event.findPointerIndex(mLookPointerId);
                    int second = event.findPointerIndex(mSecondDialogPointerId);
                    if (first >= 0 && second >= 0) {
                        float value = dialogWheelValue(event.getX(first), event.getY(first),
                                event.getX(second), event.getY(second));
                        int ticks = mDialogWheel.move(value, 28f * getResources().getDisplayMetrics().density);
                        // The engine routes wheel events to the window under its cursor.
                        if (mDirectGesture) {
                            float cx = (event.getX(first) + event.getX(second)) * .5f;
                            float cy = (event.getY(first) + event.getY(second)) * .5f;
                            for (int step = 0; step < Math.abs(ticks); step++) {
                                if (!sendDirect(ticks > 0 ? DirectTouchPolicy.WHEEL_UP : DirectTouchPolicy.WHEEL_DOWN, cx, cy)) {
                                    releaseAllInputs();
                                    return true;
                                }
                            }
                        } else if (ticks != 0) SDLActivity.onNativeMouse(0, MotionEvent.ACTION_SCROLL, 0f, ticks, false);
                    }
                }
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
                        if (mSecondDialogPointerId != -1) continue;
                        if (mDirectGesture) {
                            boolean moved = mMenuGesture.move(x, y);
                            if (moved) removeCallbacks(mStartDialogHold);
                            mLastLookX = x;
                            mLastLookY = y;
                            touchFeedback(x, y, true);
                            if (!mDialogDrag && DirectTouchPolishPolicy.listScrollAllowed(mDirectContext)) {
                                int ticks = mDirectListScroll.move(x, y, getResources().getDisplayMetrics().density);
                                if (mDirectListScroll.isScrolling()) {
                                    // Keep the original list under the touch anchor while swiping.
                                    for (int step = 0; step < Math.abs(ticks); step++) {
                                        if (!sendDirect(ticks > 0 ? DirectTouchPolicy.WHEEL_UP : DirectTouchPolicy.WHEEL_DOWN,
                                                mDirectAnchorX, mDirectAnchorY)) {
                                            cancelDirectGesture();
                                            break;
                                        }
                                    }
                                    continue;
                                }
                            }
                            if (!sendDirect(mDialogDrag ? DirectTouchPolicy.DRAG_MOVE : DirectTouchPolicy.MOVE, x, y))
                                cancelDirectGesture();
                            continue;
                        }
                        // Suppress tiny menu tap jitter until a deliberate drag.
                        if (mMenuMode && !mMenuGesture.move(x, y)) {
                            mLastLookX = x;
                            mLastLookY = y;
                            continue;
                        }
                        if (mMenuMode) removeCallbacks(mStartDialogHold);
                        float scale = MobileUiPolicy.pointerScale(mNativeMobileExperience, mMenuMode,
                                mLookSensitivity, getHeight(), mSafeArea.height());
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

                // Ending either finger ends the two-finger gesture, without a click.
                if (mSecondDialogPointerId != -1
                        && (pointerId == mLookPointerId || pointerId == mSecondDialogPointerId)) {
                    cancelDirectGesture();
                    mSecondDialogPointerId = -1;
                    mLookPointerId = -1;
                    mDialogWheel.reset();
                    mLookMotion.reset();
                    mMenuGesture.reset();
                    removeCallbacks(mStartDialogHold);
                    break;
                }

                // Release Look
                if (pointerId == mLookPointerId) {
                    removeCallbacks(mStartDialogHold);
                    if (mDirectGesture) {
                        float x = event.getX(actionIndex), y = event.getY(actionIndex);
                        int directAction = mDialogDrag ? DirectTouchPolicy.RELEASE
                                : !mDirectListScroll.isScrolling() && mMenuGesture.isTap(x, y, event.getEventTime())
                                ? DirectTouchPolicy.TAP : DirectTouchPolicy.CANCEL;
                        boolean queued = sendDirect(directAction, x, y);
                        if (!queued) sendDirect(DirectTouchPolicy.CANCEL, x, y);
                        if (queued && directAction == DirectTouchPolicy.TAP)
                            directHaptic(HapticFeedbackConstants.VIRTUAL_KEY);
                        if (queued && directAction != DirectTouchPolicy.CANCEL) touchFeedback(x, y, false);
                        else clearDirectFeedback();
                        mDirectListScroll.reset();
                        mDirectGesture = false;
                        mDialogDrag = false;
                        mLookPointerId = -1;
                        mLookMotion.reset();
                        mMenuGesture.reset();
                        break;
                    }
                    boolean wasDialogDrag = mDialogDrag;
                    endDialogDrag();
                    if (!wasDialogDrag && mMenuMode && mCurrentMouseButtonState == 0 && mMenuGesture.isTap(event.getX(actionIndex), event.getY(actionIndex), event.getEventTime())) {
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
        removeCallbacks(mStartDialogHold);
        cancelDirectGesture();
        endDialogDrag();
        mDirectListScroll.reset();
        clearDirectFeedback();
        mSecondDialogPointerId = -1;
        mDialogWheel.reset();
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
            boolean held = btn.isMouseLeft && mDialogDrag;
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

    private void drawDirectFeedback(Canvas canvas) {
        if (!mNativeMobileExperience || !mMenuMode) return;
        float alpha = mFeedbackHeld ? 1f : mFeedbackReleasedAt < 0L ? 0f
                : DirectTouchPolishPolicy.feedbackAlpha(android.os.SystemClock.uptimeMillis() - mFeedbackReleasedAt);
        if (alpha <= 0f) return;
        float dp = getResources().getDisplayMetrics().density;
        float radius = (mDialogDrag ? 14f : 11f) * dp + (1f - alpha) * 7f * dp;
        mDirectFeedbackPaint.setStyle(Paint.Style.FILL);
        mDirectFeedbackPaint.setColor(Color.argb(Math.round(32f * alpha), 224, 232, 198));
        canvas.drawCircle(mFeedbackX, mFeedbackY, radius, mDirectFeedbackPaint);
        mDirectFeedbackPaint.setStyle(Paint.Style.STROKE);
        mDirectFeedbackPaint.setStrokeWidth(1.5f * dp);
        mDirectFeedbackPaint.setColor(Color.argb(Math.round(180f * alpha), 224, 232, 198));
        canvas.drawCircle(mFeedbackX, mFeedbackY, radius, mDirectFeedbackPaint);
        if (!mFeedbackHeld) postInvalidateOnAnimation();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!mInitialized) return;

        if (!mMenuMode) {
            mSkin.drawJoystick(canvas, mJoyBaseX, mJoyBaseY, mJoyThumbX, mJoyThumbY,
                    mJoyRadius, mOverlayAlpha * mJoyOpacity, mJoyActive);
        }
        for (TouchButton btn : mButtons) {
            mSkin.drawButton(canvas, btn.id, btn.label, btn.cx, btn.cy, btn.radius,
                    mOverlayAlpha * btn.opacity, btn.isPressed, false);
        }
        drawDirectFeedback(canvas);
        // Draw above virtual controls so this escape route is always visible.
        float round = mModeBounds.height() * 0.5f;
        mModePaint.setAlpha(Math.round(180 * mOverlayAlpha));
        mModeText.setAlpha(Math.round(235 * mOverlayAlpha));
        canvas.drawRoundRect(mModeBounds, round, round, mModePaint);
        mModeText.setTextSize(mModeBounds.height() * 0.36f);
        String label = mNativeMobileExperience
                ? (mMenuMode ? (mNativeContext == TouchMath.CONTEXT_INVENTORY ? "BAG / HUD"
                        : mNativeContext == TouchMath.CONTEXT_PDA ? "PDA / HUD" : "GAME HUD") : "MENU HUD")
                : (mMenuMode ? "PLAY" : "MENU");
        mModeText.setTextSize(MobileUiPolicy.fitText(mModeText.getTextSize(), mModeText.measureText(label), mModeBounds.width() * 0.85f));
        canvas.drawText(label, mModeBounds.centerX(), mModeBounds.centerY() - (mModeText.ascent() + mModeText.descent()) / 2f, mModeText);
    }
}
