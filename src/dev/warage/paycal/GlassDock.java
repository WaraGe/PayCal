// SPDX-License-Identifier: GPL-3.0-only
package dev.warage.paycal;

import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ScrollView;

/**
 * Floating dock wrapper: auto-hides the tab bar while scrolling down and brings it back on scroll
 * up or near the top.
 *
 * <p><b>v0.4.2:</b> the 12dp backdrop blur (and its cached snapshot) is removed completely — content behind the bar is never blurred, so the clear crystal
 * glass capsule ({@link LiquidGlassTabBar} / {@link LiquidGlassDrawable#STYLE_CAPSULE}) stays sharp
 * over the scrolled page. Only the scroll auto-hide remains.
 */
final class GlassDock {
  private GlassDock() {}

  static View wrap(ScrollView page, View bar) {
    FrameLayout dock = new FrameLayout(page.getContext());
    // The floating tab bar's 4dp elevation shadow draws outside its own bounds.
    dock.setClipChildren(false);
    dock.setClipToPadding(false);
    dock.addView(bar, -1, -1);
    float d = page.getResources().getDisplayMetrics().density;
    page.setOnScrollChangeListener(new DockScroll(dock, d));
    return dock;
  }

  /** Scroll listener for the floating dock: runs the auto-hide travel logic. */
  private static final class DockScroll implements View.OnScrollChangeListener {
    final FrameLayout dock;
    final float d;
    int travel;
    boolean hidden;

    DockScroll(FrameLayout dock, float d) {
      this.dock = dock;
      this.d = d;
    }

    @Override
    public void onScrollChange(View v, int x, int y, int oldX, int oldY) {
      int delta = y - oldY;
      if (Integer.signum(delta) != Integer.signum(travel)) travel = 0;
      travel += delta;
      boolean accessible = v.getContext().getSystemService(
          android.view.accessibility.AccessibilityManager.class).isTouchExplorationEnabled();
      boolean hide = !accessible && y > 24*d && v.canScrollVertically(1)
          && (hidden ? travel > -6*d : travel > 14*d);
      if (hide == hidden || dock.getHeight() == 0) return;
      hidden = hide;
      travel = 0;
      dock.animate().translationY(hide ? dock.getHeight()+32*d : 0)
          .setDuration(hide ? 170 : 215)
          .setInterpolator(new DecelerateInterpolator())
          .start();
    }
  }
}
