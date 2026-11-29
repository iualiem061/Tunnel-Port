package com.tunport.vpn.ui.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tunport.vpn.R
import com.tunport.vpn.ui.components.entrance
import com.tunport.vpn.ui.theme.AppTheme

/**
 * The TunPort brand lockup that heads the sign-in screen (custom build):
 * the tunnel-portal mark, the conceptual name as a quiet letterspaced
 * overline, the app's display name, and the slogan. Replaces the upstream
 * onboarding carousel, whose artwork carried the original network's brand.
 */
@Composable
fun BrandLockup() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // the tunnel portal with the through-arrow (the launcher mark)
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier
                .size(132.dp)
                .entrance(0),
        )

        Text(
            text = stringResource(id = R.string.brand_concept),
            style = MaterialTheme.typography.labelMedium.copy(
                textAlign = TextAlign.Center,
                letterSpacing = 4.sp,
            ),
            color = AppTheme.textMuted,
            modifier = Modifier
                .padding(top = 14.dp)
                .entrance(1),
        )

        Text(
            text = stringResource(id = R.string.app_name),
            style = MaterialTheme.typography.headlineLarge.copy(textAlign = TextAlign.Center),
            color = AppTheme.textPrimary,
            modifier = Modifier
                .padding(top = 2.dp)
                .entrance(2),
        )

        Text(
            text = stringResource(id = R.string.brand_slogan),
            style = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Center),
            color = AppTheme.accent,
            modifier = Modifier
                .padding(top = 6.dp)
                .entrance(3),
        )
    }
}
