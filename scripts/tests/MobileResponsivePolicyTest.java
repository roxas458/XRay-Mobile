package org.openxray;
public final class MobileResponsivePolicyTest {
    private static int cases;
    private static void check(boolean value) {
        if (!value) throw new AssertionError("Responsive case " + (cases + 1));
        cases++;
    }
    public static void main(String[] args) {
        for (int width : new int[]{1920,2160,2400,2520}) {
            MobileUiPolicy.SafeArea a = new MobileUiPolicy.SafeArea(width,1080,80,0,60,0);
            MobileResponsivePolicy.Rect[] regions = MobileResponsivePolicy.gameplayRegions(a);
            float[] p = MobileResponsivePolicy.nearest(a,a.x(.05f),a.y(.08f),40,regions);
            check(MobileResponsivePolicy.free(p[0],p[1],40,regions));
            check(p[0] >= a.left+40 && p[0] <= a.right-40 && p[1]>=a.top+40 && p[1]<=a.bottom-40);
            float[] middle = MobileResponsivePolicy.nearest(a,a.x(.5f),a.y(.5f),40,regions);
            check(middle[0]==a.x(.5f) && middle[1]==a.y(.5f));
            check(MobileResponsivePolicy.dialogRadius(a,100)<=a.height()*.055f);
        }
        MobileUiPolicy.SafeArea a = new MobileUiPolicy.SafeArea(200,100,0,0,0,0);
        MobileResponsivePolicy.Rect[] full = {new MobileResponsivePolicy.Rect(0,0,200,100)};
        float[] p = MobileResponsivePolicy.nearest(a,100,50,20,full);
        check(p[0]==100 && p[1]==50);
        check(!MobileResponsivePolicy.free(100,50,20,full));
        System.out.println("Responsive layout: "+cases+" checks passed");
    }
}
