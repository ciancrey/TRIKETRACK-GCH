package com.batstate.triketrack.ui.components

import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.batstate.triketrack.ui.theme.Gray100
import com.batstate.triketrack.ui.theme.Gray300
import com.batstate.triketrack.ui.theme.Gray500
import com.batstate.triketrack.ui.theme.Gray600
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.Teal
import com.batstate.triketrack.ui.theme.Tk
import com.batstate.triketrack.ui.theme.White

/**
 * Colors for text inputs. The typed text always contrasts with the field:
 * dark text on a white field in light mode, white text on a dark field in dark mode.
 */
@Composable
fun trikeFieldColors(accent: Color = Teal): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Tk.ink,
    unfocusedTextColor = Tk.ink,
    disabledTextColor = Tk.sub,
    focusedContainerColor = Tk.card,
    unfocusedContainerColor = Tk.card,
    disabledContainerColor = Tk.soft,
    cursorColor = accent,
    focusedBorderColor = accent,
    unfocusedBorderColor = Tk.outline,
    disabledBorderColor = Tk.outline,
    focusedLabelColor = accent,
    unfocusedLabelColor = Tk.sub,
    disabledLabelColor = Tk.muted,
    focusedPlaceholderColor = Tk.muted,
    unfocusedPlaceholderColor = Tk.muted,
    disabledPlaceholderColor = Tk.muted
)
