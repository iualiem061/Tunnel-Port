package com.tunport.vpn.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tunport.vpn.ui.theme.TextDanger

import com.tunport.vpn.ui.theme.TunPortTheme
import com.tunport.vpn.ui.theme.AppTheme

@Composable
fun URTextInputLabel(
    text: String,
    inputIsValid: Boolean = true,
    modifier: Modifier = Modifier,
) {
     Column(modifier = modifier) {
         Row(
             modifier = Modifier.fillMaxWidth(),
             horizontalArrangement = Arrangement.Start
         ) {
             Text(
                 text,
                 style = TextStyle(
                     fontSize = 12.sp,
                     color = if (inputIsValid) AppTheme.textMuted else TextDanger
                 )
             )
         }
         Spacer(modifier = Modifier.height(8.dp))
     }
}

@Preview
@Composable
private fun TextInputLabelPreview() {
    TunPortTheme {
        URTextInputLabel(text = "Enter your email or phone")
    }
}
