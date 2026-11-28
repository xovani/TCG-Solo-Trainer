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
        val compact = MatchDisplayProfile.forWindow(config.smallestScreenWidthDp, maxWidth.value.toInt(), maxHeight.value.toInt()).compactControls || maxHeight < 620.dp || fontScale>1.35f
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
                            fontSize=if(compact)12.sp else 14.sp,lineHeight=if(compact)16.sp else 20.sp))){controls(compact)}
                }
            }
        }
    }
}

@Composable
internal fun MatchTurnControls(compact:Boolean, needsAttention:Boolean, canAct:Boolean, canFinish:Boolean,
    actions:()->Unit, tools:()->Unit, table:()->Unit, endTurn:()->Unit) {
    if(compact) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag("compact-match-controls"),
            horizontalArrangement=Arrangement.spacedBy(4.dp), verticalAlignment=Alignment.CenterVertically) {
            Button(onClick=actions,enabled=canAct,contentPadding=PaddingValues(horizontal=8.dp,vertical=4.dp),modifier=Modifier.testTag("pinned-actions")) {
                Text(if(needsAttention) "Resolver ação" else "Minha jogada",maxLines=1)
            }
            Button(onClick=endTurn,enabled=canFinish,contentPadding=PaddingValues(horizontal=8.dp,vertical=4.dp),modifier=Modifier.testTag("pinned-end-turn")) { Text("Encerrar turno",maxLines=1) }
            OutlinedButton(onClick=tools,contentPadding=PaddingValues(horizontal=8.dp,vertical=4.dp)){Text("Mais",maxLines=1)}
            OutlinedButton(onClick=table,contentPadding=PaddingValues(horizontal=8.dp,vertical=4.dp)){Text("Mesa",maxLines=1)}
        }
    } else {
        if(needsAttention) Text("⚠️ Há uma ação ou resolução pendente.",style=MaterialTheme.typography.labelMedium)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Button(onClick=actions,enabled=canAct,modifier=Modifier.weight(1.4f).testTag("pinned-actions")) {
                Text(if(needsAttention) "Resolver ação" else "Minha jogada")
            }
            OutlinedButton(onClick=tools,modifier=Modifier.weight(.8f)){Text("Mais")}
            OutlinedButton(onClick=table,modifier=Modifier.weight(.7f)){Text("Mesa")}
        }
        Button(onClick=endTurn,enabled=canFinish,modifier=Modifier.fillMaxWidth().testTag("pinned-end-turn")){Text("Encerrar turno")}
    }
}

@Composable
internal fun MatchWorkspaceHeader(compact:Boolean,status:String,back:()->Unit) {
    Surface(tonalElevation=3.dp,modifier=Modifier.fillMaxWidth().testTag("match-header")) {
        Row(Modifier.fillMaxWidth().padding(horizontal=10.dp,vertical=if(compact) 0.dp else 4.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                if(!compact) Text("Solo Trainer · Mesa",style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.primary)
                Text(status,style=MaterialTheme.typography.labelSmall,maxLines=2)
            }
            TextButton(onClick=back){Text(if(compact) "Sair" else "Sair da mesa",maxLines=1)}
        }
    }
}
