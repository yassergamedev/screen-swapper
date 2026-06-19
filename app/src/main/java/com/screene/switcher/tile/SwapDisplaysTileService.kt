package com.screene.switcher.tile

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.screene.switcher.R
import com.screene.switcher.shizuku.ShizukuServiceManager
import com.screene.switcher.swap.SwapTrigger

class SwapDisplaysTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    override fun onClick() {
        // TileService is destroyed when Quick Settings closes — delegate to a foreground
        // service so the Shizuku swap can finish.
        unlockAndRun {
            SwapTrigger.triggerSwap(applicationContext)
        }
    }

    private fun updateTileState() {
        val tile = qsTile ?: return
        val ready = ShizukuServiceManager.isShizukuRunning() &&
            ShizukuServiceManager.hasShizukuPermission()
        tile.state = if (ready) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.subtitle = if (ready) {
            getString(R.string.tile_ready)
        } else {
            getString(R.string.tile_setup_required)
        }
        tile.updateTile()
    }
}
