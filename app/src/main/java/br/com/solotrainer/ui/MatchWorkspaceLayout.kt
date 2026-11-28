package br.com.solotrainer.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clipToBounds

/** Measure controls outside the table, with one horizontally scrollable row on short screens. */
@Composable
internal fun MatchWorkspaceFrame(
    header: @Composable (Boolean) -> Unit,
    table: @Composable () -> Unit,
    controls: @Composable (Boolean) -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val config = LocalConfiguration.current
        val fontScale=LocalDensity.current.fontScale
        val compact = MatchDisplayProfile.forWindow(config.smallestScreenWidthDp, maxWidth.value.toInt(), maxHeight.value.toInt()).compactControls || maxHeight < 820.dp || fontScale>1.35f
        val barLimit=(maxHeight*.26f).coerceAtLeast(52.dp)
        Column(Modifier.fillMaxSize().testTag("match-workspace")) {
            header(compact)
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clipToBounds().testTag("match-table-viewport")) {
                CompositionLocalProvider(LocalMatchViewport provides MatchViewport(maxWidth.value,maxHeight.value,fontScale)){table()}
            }
            Surface(tonalElevation = 8.dp, shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth().heightIn(max=barLimit).testTag("match-fixed-controls")) {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = if(compact)6.dp else 10.dp, vertical = if(compact) 2.dp else 7.dp),
                    verticalArrangement = Arrangement.spacedBy(if(compact) 2.dp else 6.dp)) {
                    MaterialTheme(colorScheme=MaterialTheme.colorScheme,shapes=MaterialTheme.shapes,
                        typography=MaterialTheme.typography.copy(labelLarge=MaterialTheme.typography.labelLarge.copy(
                            fontSize=14.sp,lineHeight=20.sp))){controls(compact)}
                }
            }
        }
    }
}

@Composable
internal fun MatchTurnControls(compact:Boolean, needsAttention:Boolean, canAct:Boolean, canFinish:Boolean,
    actions:()->Unit, tools:()->Unit, table:()->Unit, endTurn:()->Unit) {
    Row(Modifier.fillMaxWidth().testTag(if(compact)"compact-match-controls" else "regular-match-controls"),
        horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.CenterVertically) {
        Button(onClick=actions,enabled=canAct,contentPadding=PaddingValues(horizontal=8.dp,vertical=8.dp),
            modifier=Modifier.weight(1.25f).heightIn(min=52.dp).testTag("pinned-actions")) {
            Text(if(needsAttention)"Resolver ação" else "Minha jogada",textAlign=androidx.compose.ui.text.style.TextAlign.Center)
        }
        Button(onClick=endTurn,enabled=canFinish,contentPadding=PaddingValues(horizontal=8.dp,vertical=8.dp),
            modifier=Modifier.weight(1.25f).heightIn(min=52.dp).testTag("pinned-end-turn")) {
            Text("Encerrar turno",textAlign=androidx.compose.ui.text.style.TextAlign.Center)
        }
        OutlinedButton(onClick=tools,contentPadding=PaddingValues(horizontal=8.dp,vertical=8.dp),modifier=Modifier.weight(.8f).heightIn(min=52.dp)){Text("Mais")}
        OutlinedButton(onClick=table,contentPadding=PaddingValues(horizontal=8.dp,vertical=8.dp),modifier=Modifier.weight(.8f).heightIn(min=52.dp)){Text("Mesa")}
    }
}

@Composable
internal fun MatchWorkspaceHeader(compact:Boolean,status:String,back:()->Unit,clock:@Composable ()->Unit={}) {
    Surface(tonalElevation=3.dp,modifier=Modifier.fillMaxWidth().testTag("match-header")) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val narrowHeader=maxWidth<600.dp
            Column(Modifier.fillMaxWidth().padding(horizontal=10.dp,vertical=3.dp)) {
                if(narrowHeader) {
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        Text("Pokémon TCG Solo Trainer",style=MaterialTheme.typography.titleSmall,color=MaterialTheme.colorScheme.primary,modifier=Modifier.weight(1f))
                        TextButton(onClick=back){Text("Sair da mesa")}
                    }
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        Text(status,style=MaterialTheme.typography.labelSmall,modifier=Modifier.weight(1f))
                        Box(Modifier.weight(1f),contentAlignment=Alignment.Center){clock()}
                    }
                } else Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("Pokémon TCG Solo Trainer",style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.primary)
                        Text(status,style=MaterialTheme.typography.labelSmall)
                    }
                    Box(Modifier.weight(1f),contentAlignment=Alignment.Center){clock()}
                    Box(Modifier.weight(1f),contentAlignment=Alignment.CenterEnd){TextButton(onClick=back){Text("Sair da mesa")}}
                }
                HorizontalDivider(color=MaterialTheme.colorScheme.primary.copy(alpha=.22f))
            }
        }
    }
}
