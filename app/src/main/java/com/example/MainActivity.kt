package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        Scaffold(
          modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1C1B1F)), // Hardware specialist deep slate background
          contentWindowInsets = WindowInsets.systemBars
        ) { innerPadding ->
          TerminalEmulatorApp(
            modifier = Modifier
              .padding(innerPadding)
              .fillMaxSize()
          )
        }
      }
    }
  }
}

@Composable
fun TerminalEmulatorApp(
  modifier: Modifier = Modifier,
  viewModel: RetroLinuxViewModel = viewModel()
) {
  val lines by viewModel.terminalLines.collectAsState()
  val inputCommand by viewModel.commandInput.collectAsState()
  val currentPath by viewModel.currentPath.collectAsState()
  val isBooting by viewModel.isBooting.collectAsState()
  val theme by viewModel.terminalTheme.collectAsState()
  val scanlinesEnabled by viewModel.scanlinesEnabled.collectAsState()
  val soundEnabled by viewModel.soundEnabled.collectAsState()
  val cursorVisible by viewModel.cursorVisible.collectAsState()

  val focusRequester = remember { FocusRequester() }
  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current

  // Auto focus terminal on launch
  LaunchedEffect(isBooting) {
    if (!isBooting) {
      focusRequester.requestFocus()
      keyboardController?.show()
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(Color(0xFF1C1B1F)) // Elegant specialist workbench slate
      .padding(14.dp),
    verticalArrangement = Arrangement.SpaceBetween,
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    // 1. Top Panel / Bezel Label info
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 4.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "TURBO 33MHz",
        color = Color(0xFFEF5350),
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        fontFamily = FontFamily.Monospace,
        modifier = Modifier
          .border(1.dp, Color(0xFF8C1D18), RoundedCornerShape(4.dp))
          .padding(horizontal = 6.dp, vertical = 2.dp)
      )

      Text(
        text = "SYSTEM SHELL v0.11",
        color = Color(0xFFE6E1E5),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        fontFamily = FontFamily.Monospace
      )

      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(8.dp)
            .background(if (isBooting) Color(0xFFFFB300) else Color(0xFF00FF41), CircleShape)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = if (isBooting) "BOOTING" else "READY",
          color = if (isBooting) Color(0xFFFFB300) else Color(0xFFE6E1E5),
          fontSize = 10.sp,
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Bold
        )
      }
    }

    // 2. Hardware-style Bezel curved viewport with rounded corners
    Box(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .padding(vertical = 6.dp)
        .shadow(24.dp, RoundedCornerShape(28.dp))
        .background(Color(0xFF2B2930), RoundedCornerShape(28.dp)) // Dark control plastic chassis
        .border(4.dp, Color(0xFF49454F), RoundedCornerShape(28.dp)) // Hardware bezel border style
        .padding(10.dp)
    ) {
      // Screen container with inner phosphor tube glass effect
      Box(
        modifier = Modifier
          .fillMaxSize()
          .clip(RoundedCornerShape(20.dp))
          .background(Color(0xFF000000)) // Pure deep flat canvas block
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
          ) {
            focusRequester.requestFocus()
            keyboardController?.show()
          }
      ) {
        val listState = rememberLazyListState()

        // Auto Scroll to bottom logic
        LaunchedEffect(lines.size) {
          if (lines.isNotEmpty()) {
            listState.animateScrollToItem(lines.size - 1)
          }
        }

        // Selected Phosphor colors custom styling
        val colorVal = Color(theme.textColor)
        val textShadow = Shadow(
          color = Color(theme.glowColor),
          offset = Offset(0f, 0f),
          blurRadius = 6f
        )
        val monoStyle = TextStyle(
          color = colorVal,
          fontFamily = FontFamily.Monospace,
          fontSize = 13.sp,
          lineHeight = 18.sp,
          shadow = textShadow
        )

        LazyColumn(
          state = listState,
          modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
          contentPadding = PaddingValues(bottom = 40.dp)
        ) {
          // BIOS ASCII Art block
          item {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Text(
                text = """
                   .---.
                  /     \
                  \.@-@./
                  /`\_/`\
                 //  _  \\
                | \_/'\_/ |
                 \_______/
                """,
                style = monoStyle,
                fontWeight = FontWeight.Bold,
                lineHeight = 11.sp,
                fontSize = 10.sp,
                modifier = Modifier.padding(bottom = 6.dp)
              )
              Text(
                text = "RETRO LINUX v0.11",
                style = monoStyle.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                modifier = Modifier.padding(bottom = 2.dp)
              )
              Text(
                text = "Linus Torvalds' 1991 Kernel Shell",
                style = monoStyle.copy(fontSize = 10.sp, color = colorVal.copy(alpha = 0.7f))
              )
              Text(
                text = "--------------------------------------",
                style = monoStyle,
                color = colorVal.copy(alpha = 0.4f)
              )
            }
          }

          // Output statements from command simulator
          items(lines) { terminalLine ->
            when (terminalLine.type) {
              LineType.BOOT -> {
                Text(
                  text = terminalLine.text,
                  style = monoStyle,
                  fontWeight = FontWeight.Normal
                )
              }
              LineType.ERROR -> {
                Text(
                  text = terminalLine.text,
                  style = monoStyle.copy(color = Color(0xFFF2B8B5)),
                  fontWeight = FontWeight.SemiBold
                )
              }
              LineType.INPUT -> {
                Text(
                  text = terminalLine.text,
                  style = monoStyle,
                  fontWeight = FontWeight.Bold
                )
              }
              LineType.OUTPUT -> {
                Text(
                  text = terminalLine.text,
                  style = monoStyle
                )
              }
            }
          }

          // Interactive Command string block prompt lines
          if (!isBooting) {
            item {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                val currentPromptPrefix = "${if (currentPath == "/") "" else currentPath}/# "
                Text(
                  text = currentPromptPrefix,
                  style = monoStyle,
                  fontWeight = FontWeight.Bold
                )

                Box(
                  modifier = Modifier.weight(1f),
                  contentAlignment = Alignment.CenterStart
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                      text = inputCommand,
                      style = monoStyle,
                      fontWeight = FontWeight.Normal
                    )
                    if (cursorVisible) {
                      Box(
                        modifier = Modifier
                          .width(8.dp)
                          .height(14.dp)
                          .background(colorVal.copy(alpha = 0.85f))
                      )
                    }
                  }

                  // Standard invisible BasicTextField hook
                  BasicTextField(
                    value = inputCommand,
                    onValueChange = { newVal ->
                      if (newVal.length > inputCommand.length) {
                        viewModel.playClickSound(1400)
                      } else if (newVal.length < inputCommand.length) {
                        viewModel.playClickSound(1100)
                      }
                      viewModel.onCommandChange(newVal)
                    },
                    modifier = Modifier
                      .fillMaxWidth()
                      .focusRequester(focusRequester),
                    textStyle = TextStyle(color = Color.Transparent),
                    cursorBrush = SolidColor(Color.Transparent),
                    keyboardOptions = KeyboardOptions(
                      imeAction = ImeAction.Send,
                      autoCorrectEnabled = false
                    ),
                    keyboardActions = KeyboardActions(
                      onSend = {
                        viewModel.executeCurrentCommand()
                      }
                    )
                  )
                }
              }
            }
          }
        }

        // Hardware Scanline overlay effect
        if (scanlinesEnabled) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 4f
            for (y in 0..size.height.toInt() step step.toInt()) {
              drawLine(
                color = Color.Black.copy(alpha = 0.18f),
                start = Offset(0f, y.toFloat()),
                end = Offset(size.width, y.toFloat()),
                strokeWidth = 1.0f
              )
            }
          }
        }

        // Inner viewport screen ambient phosphor greenish/amber glow overlay
        val scanAlpha = if (theme == TerminalTheme.GREEN) 0.08f else if (theme == TerminalTheme.AMBER) 0.06f else 0.04f
        Box(
          modifier = Modifier
            .fillMaxSize()
            .border(2.dp, Color(theme.textColor).copy(alpha = scanAlpha), RoundedCornerShape(20.dp))
        )
      }
    }

    // 3. Hardware / Specialist Input field controller + Action Submit layout
    if (!isBooting) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Left input bezel panel
        Box(
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .background(Color(0xFF2B2930), RoundedCornerShape(24.dp))
            .border(1.dp, Color(0xFF49454F), RoundedCornerShape(24.dp))
            .clickable {
              focusRequester.requestFocus()
              keyboardController?.show()
            }
            .padding(horizontal = 16.dp),
          contentAlignment = Alignment.CenterStart
        ) {
          if (inputCommand.isEmpty()) {
            Text(
              text = "Type command...",
              color = Color(0xFF938F99),
              fontSize = 13.sp,
              fontFamily = FontFamily.Monospace
            )
          } else {
            Text(
              text = inputCommand,
              color = Color(0xFFE6E1E5),
              fontSize = 13.sp,
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.Medium
            )
          }
        }

        // Hardware specialist signature lavender primary submit action button
        Box(
          modifier = Modifier
            .size(48.dp)
            .shadow(4.dp, CircleShape)
          .background(Color(0xFFD0BCFF), CircleShape) // Standard signature M3 hardware Lavender tone
          .clip(CircleShape)
          .clickable {
            if (inputCommand.isNotEmpty()) {
              viewModel.executeCurrentCommand()
            } else {
              focusRequester.requestFocus()
              keyboardController?.show()
            }
          },
          contentAlignment = Alignment.Center
        ) {
          // Classic Vector Arrow pointer
          Text(
            text = "↵",
            color = Color(0xFF381E72),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }
    }

    // 4. Physical Controller Console / Bezel Knobs
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 4.dp)
        .background(Color(0xFF211F24), RoundedCornerShape(16.dp))
        .border(1.5.dp, Color(0xFF49454F), RoundedCornerShape(16.dp))
        .padding(8.dp),
      horizontalArrangement = Arrangement.SpaceAround,
      verticalAlignment = Alignment.CenterVertically
    ) {
      // Color selection knob
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        ButtonKnob(
          onClick = { viewModel.toggleTheme() },
          label = "PHOSPHOR"
        ) {
          Box(
            modifier = Modifier
              .size(14.dp)
              .background(Color(theme.textColor), CircleShape)
          )
        }
        Text(
          text = when (theme) {
            TerminalTheme.GREEN -> "GREEN"
            TerminalTheme.WHITE -> "WHITE"
            TerminalTheme.AMBER -> "AMBER"
          },
          color = Color(0xFF938F99),
          fontSize = 9.sp,
          fontFamily = FontFamily.Monospace,
          modifier = Modifier.padding(top = 2.dp)
        )
      }

      // Scanline adjustments knob
      ButtonKnob(
        onClick = { viewModel.toggleScanlines() },
        label = "CRT SCAN"
      ) {
        Box(
          modifier = Modifier
            .size(14.dp)
            .background(if (scanlinesEnabled) Color(0xFF4CAF50) else Color(0xFFF2B8B5), CircleShape)
        )
      }

      // Key click Buzz selector
      ButtonKnob(
        onClick = { viewModel.toggleSound() },
        label = "AUDIO"
      ) {
        Text(
          text = if (soundEnabled) "ON" else "OFF",
          color = if (soundEnabled) Color(0xFF4CAF50) else Color(0xFFF2B8B5),
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
          fontFamily = FontFamily.Monospace
        )
      }

      // Quick help trigger button
      ButtonKnob(
        onClick = {
          if (!isBooting) {
            viewModel.onCommandChange("help")
            viewModel.executeCurrentCommand()
          }
        },
        label = "HELP CMD"
      ) {
        Text(
          text = "HELP",
          color = Color(0xFF938F99),
          fontSize = 9.sp,
          fontWeight = FontWeight.Bold,
          fontFamily = FontFamily.Monospace
        )
      }

      // Physical reboot button
      ButtonKnob(
        onClick = { viewModel.runBootSequence() },
        label = "REBOOT"
      ) {
        Text(
          text = "RST",
          color = Color(0xFFF2B8B5),
          fontSize = 11.sp,
          fontWeight = FontWeight.ExtraBold,
          fontFamily = FontFamily.Monospace
        )
      }
    }
  }
}

@Composable
fun ButtonKnob(
  onClick: () -> Unit,
  label: String,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit
) {
  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center
  ) {
    Text(
      text = label,
      color = Color(0xFFCFD8DC),
      fontWeight = FontWeight.Bold,
      fontSize = 9.sp,
      fontFamily = FontFamily.Monospace,
      modifier = Modifier.padding(bottom = 4.dp)
    )

    Box(
      modifier = Modifier
        .size(36.dp)
        .shadow(4.dp, CircleShape)
        .background(Color(0xFF455A64), CircleShape)
        .border(2.dp, Color(0xFF37474F), CircleShape)
        .clip(CircleShape)
        .clickable(onClick = onClick),
      contentAlignment = Alignment.Center
    ) {
      content()
    }
  }
}
