package com.example

import android.graphics.Color
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.audio.configureAppCheck
import com.example.game.GlTextureView
import com.example.ui.DriveHudScreen
import com.example.ui.DriveViewModel
import com.example.ui.theme.SunflowerDriveTheme

class MainActivity : ComponentActivity() {
  private val viewModel: DriveViewModel by viewModels()
  private var glTextureView: GlTextureView? = null

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
    )

    setContent {
      SunflowerDriveTheme {
        DriveHudScreen(
          viewModel = viewModel,
          onGlViewCreated = { glTextureView = it },
        )
      }
    }
  }

  override fun onResume() {
    super.onResume()
    glTextureView?.onResume()
    viewModel.onActivityResume()
  }

  override fun onPause() {
    super.onPause()
    glTextureView?.onPause()
    viewModel.onActivityPause()
  }

  override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
    if (event != null && event.repeatCount == 0) {
      when (keyCode) {
        KeyEvent.KEYCODE_C -> {
          viewModel.toggleCruise()
          return true
        }
        KeyEvent.KEYCODE_F -> {
          viewModel.toggleFly()
          return true
        }
        KeyEvent.KEYCODE_O,
        KeyEvent.KEYCODE_TAB -> {
          viewModel.toggleAutoDrive()
          return true
        }
        KeyEvent.KEYCODE_H -> {
          viewModel.triggerHorn()
          return true
        }
        KeyEvent.KEYCODE_G,
        KeyEvent.KEYCODE_K -> {
          viewModel.capturePhoto()
          return true
        }
        KeyEvent.KEYCODE_R -> {
          viewModel.cycleWeather()
          return true
        }
        KeyEvent.KEYCODE_M -> {
          viewModel.toggleSound()
          return true
        }
        KeyEvent.KEYCODE_V -> {
          viewModel.cycleCamera()
          return true
        }
        KeyEvent.KEYCODE_ENTER -> {
          val curState = viewModel.uiState.value
          if (curState.inMenu) {
            viewModel.startOrResumeFromMenu()
            return true
          } else if (!curState.isPaused && curState.mission.mode != com.example.game.MissionMode.PLAY) {
            viewModel.confirmMissionBanner()
            return true
          }
        }
        KeyEvent.KEYCODE_SPACE -> {
          val curState = viewModel.uiState.value
          if (curState.inMenu) {
            viewModel.startOrResumeFromMenu()
            return true
          } else if (!curState.isPaused && curState.mission.mode != com.example.game.MissionMode.PLAY) {
            viewModel.confirmMissionBanner()
            return true
          } else {
            viewModel.setHandbrake(true)
            return true
          }
        }
        KeyEvent.KEYCODE_P,
        KeyEvent.KEYCODE_ESCAPE -> {
          viewModel.togglePause()
          return true
        }
      }
    }
    when (keyCode) {
      KeyEvent.KEYCODE_W,
      KeyEvent.KEYCODE_DPAD_UP -> {
        viewModel.setGas(true)
        return true
      }
      KeyEvent.KEYCODE_S,
      KeyEvent.KEYCODE_DPAD_DOWN -> {
        viewModel.setReverse(true)
        return true
      }
      KeyEvent.KEYCODE_A,
      KeyEvent.KEYCODE_DPAD_LEFT -> {
        viewModel.setLeft(true)
        return true
      }
      KeyEvent.KEYCODE_D,
      KeyEvent.KEYCODE_DPAD_RIGHT -> {
        viewModel.setRight(true)
        return true
      }
      KeyEvent.KEYCODE_SPACE -> {
        viewModel.setHandbrake(true)
        return true
      }
    }
    return super.onKeyDown(keyCode, event)
  }

  override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
    when (keyCode) {
      KeyEvent.KEYCODE_W,
      KeyEvent.KEYCODE_DPAD_UP -> {
        viewModel.setGas(false)
        return true
      }
      KeyEvent.KEYCODE_S,
      KeyEvent.KEYCODE_DPAD_DOWN -> {
        viewModel.setReverse(false)
        return true
      }
      KeyEvent.KEYCODE_A,
      KeyEvent.KEYCODE_DPAD_LEFT -> {
        viewModel.setLeft(false)
        return true
      }
      KeyEvent.KEYCODE_D,
      KeyEvent.KEYCODE_DPAD_RIGHT -> {
        viewModel.setRight(false)
        return true
      }
      KeyEvent.KEYCODE_SPACE -> {
        viewModel.setHandbrake(false)
        return true
      }
    }
    return super.onKeyUp(keyCode, event)
  }
}
