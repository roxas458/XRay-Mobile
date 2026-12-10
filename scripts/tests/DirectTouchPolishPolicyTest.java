package org.openxray;
public final class DirectTouchPolishPolicyTest {
    private static int cases;
    private static void check(boolean b) { if (!b) throw new AssertionError("Polish check " + (cases+1)); cases++; }
    public static void main(String[] args) {
        check(DirectTouchPolishPolicy.listScrollAllowed(TouchMath.CONTEXT_MAIN_MENU));
        check(DirectTouchPolishPolicy.listScrollAllowed(TouchMath.CONTEXT_DIALOG));
        check(DirectTouchPolishPolicy.listScrollAllowed(TouchMath.CONTEXT_INVENTORY));
        check(!DirectTouchPolishPolicy.listScrollAllowed(TouchMath.CONTEXT_PDA));
        check(!DirectTouchPolishPolicy.listScrollAllowed(TouchMath.CONTEXT_GAME));
        DirectTouchPolishPolicy.ListScroll s = new DirectTouchPolishPolicy.ListScroll();
        check(s.move(0,100,1)==0);
        s.begin(100,100);
        check(s.move(101,108,1)==0 && !s.isScrolling());
        check(s.move(150,115,1)==0 && !s.isScrolling());
        s.begin(100,100);
        check(s.move(101,118,1)==1 && s.isScrolling());
        check(s.move(102,127,1)==0);
        check(s.move(103,136,1)==1);
        check(s.move(103,118,1)==-1);
        check(s.move(103,1000,1)==4);
        check(s.move(103,1000,1)==0);
        s.reset();
        check(!s.isScrolling() && s.move(100,500,1)==0);
        s.begin(0,0);
        check(s.move(0,20,2)==0 && !s.isScrolling());
        check(s.move(0,36,2)==1);
        check(DirectTouchPolishPolicy.feedbackAlpha(0)==1f);
        check(DirectTouchPolishPolicy.feedbackAlpha(90)==.5f);
        check(DirectTouchPolishPolicy.feedbackAlpha(180)==0f);
        check(DirectTouchPolishPolicy.feedbackAlpha(-1)==0f);
        System.out.println("Direct touch polish: "+cases+" checks passed");
    }
}
