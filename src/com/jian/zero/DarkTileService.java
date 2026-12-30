package com.jian.zero;

import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

import java.lang.reflect.Method;

public class DarkTileService extends TileService {

    @Override
    public void onStartListening() {
        super.onStartListening();
        updateTile();
    }

    @Override
    public void onClick() {
        super.onClick();
        collapseStatusBar();

        Intent i = new Intent(this, DarkOverlayService.class);
        i.setAction(DarkOverlayService.ACTION_PANEL);
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                startForegroundService(i);
            } else {
                startService(i);
            }
        } catch (Exception e) {
        }
    }

    private void collapseStatusBar() {
        try {
            Object sbm = getSystemService("statusbar");
            if (sbm == null) return;
            Method m = sbm.getClass().getMethod("collapsePanels");
            m.invoke(sbm);
        } catch (Throwable t) {
        }
    }

    private void updateTile() {
        Tile t = getQsTile();
        if (t == null) return;
        t.setState(Prefs.isDimOn(this) ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        t.updateTile();
    }
}