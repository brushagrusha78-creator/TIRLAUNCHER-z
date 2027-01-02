/*
 * Zalith Launcher 2
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.ui.screens.content

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.cardgrid.state.rememberCardGridState
import com.movtery.guide.GuideSide
import com.movtery.guide.LocalGuideStep
import com.movtery.guide.guideNode
import com.movtery.petlib.PetAnimation
import com.movtery.petlib.PetTapReaction
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.account.getAccountTypeName
import com.movtery.zalithlauncher.game.account.wardrobe.cape.AccountCapeStore
import com.movtery.zalithlauncher.game.account.wardrobe.skin.AccountSkinStore
import com.movtery.zalithlauncher.game.account.wardrobe.skin.ResolvedAccountSkin
import com.movtery.zalithlauncher.game.account.wardrobe.skin.toArmModel
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.setting.enums.ActionMenuSide
import com.movtery.zalithlauncher.ui.base.BaseScreen
import com.movtery.zalithlauncher.ui.components.AnimatedDirection
import com.movtery.zalithlauncher.ui.components.BackgroundCard
import com.movtery.zalithlauncher.ui.components.CutoutBox
import com.movtery.zalithlauncher.ui.components.MarqueeText
import com.movtery.zalithlauncher.ui.components.PetModelView
import com.movtery.zalithlauncher.ui.components.animated
import com.movtery.zalithlauncher.ui.components.rememberAnimatedContext
import com.movtery.zalithlauncher.ui.guide.GuideKeys
import com.movtery.zalithlauncher.ui.screens.NestedNavKey
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.screens.content.elements.CommonVersionInfoLayout
import com.movtery.zalithlauncher.ui.screens.content.elements.PlayerFace
import com.movtery.zalithlauncher.ui.screens.content.elements.VersionIconImage
import com.movtery.zalithlauncher.ui.screens.content.home.HomeGrid
import com.movtery.zalithlauncher.ui.screens.content.home.LocalActionMenuDrag
import com.movtery.zalithlauncher.ui.screens.content.home.actionMenuDragAnchor
import com.movtery.zalithlauncher.ui.screens.content.home.actionMenuDragExclusion
import com.movtery.zalithlauncher.ui.screens.content.home.rememberActionMenuDragState
import com.movtery.zalithlauncher.ui.screens.content.home.server.LocalServerCardQuickPlay
import com.movtery.zalithlauncher.ui.screens.content.home.version.LocalHomeCardLauncher
import com.movtery.zalithlauncher.ui.screens.content.home.version.LocalHomeCardVersionSettings
import com.movtery.zalithlauncher.ui.screens.content.settings.layouts.CardPosition
import com.movtery.zalithlauncher.ui.screens.content.settings.layouts.rememberSettingsCardShape
import com.movtery.zalithlauncher.utils.logging.Logger
import com.movtery.zalithlauncher.viewmodel.ScreenBackStackViewModel
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

private const val TAG = "LauncherScreen"
private const val ContentWeight = 7f
private const val ActionMenuWeight = 3f

/**
 * 操作菜单停泊槽位与屏幕边缘的间距
 */
private val ActionMenuOuterPadding = 12.dp

@Composable
fun LauncherScreen(
    backStackViewModel: ScreenBackStackViewModel,
    openFolder: () -> Unit,
    navigateToVersions: (Version) -> Unit,
    onLaunchGame: (Version?) -> Unit,
    onQuickPlayServer: (Version?, String) -> Unit,
    onOpenLink: (String) -> Unit,
    startGuideOnce: (GuideKeys.Keys) -> Unit,
) {
    LaunchedEffect(Unit) {
        //发起新手引导
        startGuideOnce(GuideKeys.Main)
    }

    BaseScreen(
        screenKey = NormalNavKey.LauncherMain,
        currentKey = backStackViewModel.mainScreen.currentKey
    ) { isVisible ->
        val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        val dockedSide = LauncherSettings.launcherActionMenuSide.state
        val dragState = rememberActionMenuDragState(
            onCommit = { side -> LauncherSettings.launcherActionMenuSide.save(side) }
        )
        dragState.dockedSide = dockedSide
        dragState.isRtl = isRtl

        LaunchedEffect(isVisible) {
            //屏幕切走时打断进行中的拖拽
            if (!isVisible) dragState.onDragCancel()
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .tirSnow()
                .onGloballyPositioned { coordinates ->
                    dragState.parentOrigin = coordinates.positionInRoot()
                }
        ) {
            val parentWidthPx = constraints.maxWidth.toFloat()
            dragState.parentWidthPx = parentWidthPx
            dragState.outerPaddingPx = with(LocalDensity.current) { ActionMenuOuterPadding.toPx() }
            dragState.menuSpanPx = parentWidthPx * (ActionMenuWeight / (ActionMenuWeight + ContentWeight))

            //拖拽期间以预览侧为准
            val effectiveSide = dragState.previewSide ?: dockedSide

            //卡片尺寸与停泊槽内容区保持一致
            val cardWidth = maxWidth * (ActionMenuWeight / (ActionMenuWeight + ContentWeight)) - ActionMenuOuterPadding
            val cardHeight = maxHeight - ActionMenuOuterPadding * 2

            val toAccountManageScreen: () -> Unit = {
                backStackViewModel.mainScreen.navigateTo(
                    screenKey = NestedNavKey.AccountManager(FirstLoginMenu.NONE),
                    useClassEquality = true
                )
            }
            val toVersionManageScreen: () -> Unit = {
                backStackViewModel.mainScreen.removeAndNavigateTo(
                    remove = NestedNavKey.VersionSettings::class,
                    screenKey = NormalNavKey.VersionsManager
                )
            }
            val toVersionSettingsScreen: () -> Unit = {
                VersionsManager.currentVersion.value?.let { version ->
                    navigateToVersions(version)
                }
            }

            // 内容区域
            Row(modifier = Modifier.fillMaxSize()) {
                // ActionMenu 对接到了 Start，留出空位
                if (dockedSide == ActionMenuSide.START) {
                    Spacer(modifier = Modifier.weight(ActionMenuWeight))
                }

                CompositionLocalProvider(
                    LocalUriHandler provides object : UriHandler {
                        override fun openUri(uri: String) {
                            onOpenLink(uri)
                        }
                    }
                ) {
                    ContentMenu(
                        modifier = Modifier
                            .guideNode(
                                key = GuideKeys.Main.Step.CardTip,
                                holeShape = RectangleShape
                            )
                            .weight(ContentWeight)
                            .offset { IntOffset(x = dragState.previewShift.value.roundToInt(), y = 0) },
                        isVisible = isVisible,
                        onLaunchGame = { version ->
                            onLaunchGame(version)
                        },
                        onNewVersion = { backStackViewModel.navigateToDownload() },
                        onFolder = openFolder,
                        onSkins = {
                            backStackViewModel.mainScreen.navigateTo(
                                screenKey = NestedNavKey.AccountManager(FirstLoginMenu.NONE),
                                useClassEquality = true
                            )
                        },
                        onControls = {
                            val settings = backStackViewModel.settingsScreen
                            if (settings.backStack.lastOrNull() != NormalNavKey.Settings.ControlManager) {
                                settings.backStack.add(NormalNavKey.Settings.ControlManager)
                            }
                            backStackViewModel.mainScreen.removeAndNavigateTo(
                                removes = backStackViewModel.clearBeforeNavKeys,
                                screenKey = settings
                            )
                        }
                    )
                }

                // ActionMenu 对接到了 End，留出空位
                if (dockedSide == ActionMenuSide.END) {
                    Spacer(modifier = Modifier.weight(ActionMenuWeight))
                }
            }

            CompositionLocalProvider(LocalActionMenuDrag provides dragState) {
                Box(
                    modifier = Modifier
                        .offset {
                            val translation = if (dragState.floating) {
                                dragState.cardPosition
                            } else {
                                dragState.landingOf(effectiveSide) + dragState.settleOffset.value
                            }
                            val x = if (isRtl) parentWidthPx - cardWidth.toPx() - translation.x else translation.x
                            IntOffset(x.roundToInt(), translation.y.roundToInt())
                        }
                        .size(cardWidth, cardHeight)
                ) {
                    ActionMenu(
                        modifier = Modifier.fillMaxSize(),
                        isVisible = isVisible,
                        dockedSide = dockedSide,
                        onLaunchGame = onLaunchGame,
                        swapDirection = if (dockedSide == ActionMenuSide.END) AnimatedDirection.Right else AnimatedDirection.Left,
                        pickUpScale = { dragState.scale },
                        toAccountManageScreen = toAccountManageScreen,
                        toVersionManageScreen = toVersionManageScreen,
                        toVersionSettingsScreen = toVersionSettingsScreen
                    )
                }
            }
        }
    }
}

@Composable
private fun ContentMenu(
    isVisible: Boolean,
    onLaunchGame: (Version) -> Unit,
    onNewVersion: () -> Unit,
    onFolder: () -> Unit,
    onSkins: () -> Unit,
    onControls: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ctx = rememberAnimatedContext(isVisible = isVisible)
    val versions by VersionsManager.versions.collectAsStateWithLifecycle()
    val current by VersionsManager.currentVersion.collectAsStateWithLifecycle()
    val version = current
    val info = version?.getVersionInfo()

    Row(
        modifier = modifier
            .fillMaxSize()
            .animated(ctx)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Метки версии и загрузчика
        if (info != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoChip(info.minecraftVersion, highlighted = true)
                info.primaryLoader?.let { InfoChip(it.loader.displayName) }
            }
        }

        Text(
            text = version?.getVersionName() ?: "Нет версии",
            maxLines = 1,
            style = MaterialTheme.typography.headlineMedium
        )
        TirPlaytime(version)

        val launchChecked = rememberTirLaunch(onLaunchGame)
        val scope = rememberCoroutineScope()
        var optimizing by remember { mutableStateOf(false) }
        var optimizeResult by remember { mutableStateOf<String?>(null) }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            modifier = Modifier
                .width(160.dp)
                .height(44.dp),
            shape = MaterialTheme.shapes.large,
            onClick = {
                if (version != null) launchChecked(version) else onNewVersion()
            }
        ) {
            Icon(
                modifier = Modifier.size(24.dp),
                painter = painterResource(R.drawable.ic_play_arrow_filled),
                contentDescription = null
            )
            Text(
                modifier = Modifier.padding(start = 8.dp),
                text = "Играть",
                style = MaterialTheme.typography.titleMedium
            )
        }

        }

        optimizeResult?.let { result ->
            AlertDialog(
                onDismissRequest = { optimizeResult = null },
                title = { Text("Оптимизация") },
                text = { Text(result, modifier = Modifier.verticalScroll(rememberScrollState())) },
                confirmButton = {
                    TextButton(onClick = { optimizeResult = null }) { Text("ОК") }
                }
            )
        }

        Text(
            text = "TIRlauncher на базе Zalith Launcher 2 · неофициальная модификация",
            style = MaterialTheme.typography.labelSmall
        )

        TirUpdateScreen()

        // Таймер, справа от него скины и оптимизация
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TirNewYearCard()
            OutlinedButton(
                modifier = Modifier.height(40.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                shape = MaterialTheme.shapes.large,
                onClick = onFolder
            ) {
                Text("Папка", maxLines = 1, softWrap = false)
            }
            TirStyle()
            OutlinedButton(
                modifier = Modifier.height(40.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                shape = MaterialTheme.shapes.large,
                onClick = onSkins
            ) {
                Text("Скины", maxLines = 1, softWrap = false)
            }
            OutlinedButton(
                modifier = Modifier.height(40.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                shape = MaterialTheme.shapes.large,
                enabled = !optimizing && version != null,
                onClick = {
                    val target = version ?: return@OutlinedButton
                    val loader = target.getVersionInfo()?.primaryLoader?.loader?.displayName?.lowercase().orEmpty()
                    val minecraft = target.getVersionInfo()?.minecraftVersion.orEmpty()
                    optimizing = true
                    scope.launch {
                        optimizeResult = withContext(Dispatchers.IO) {
                            runCatching {
                                recordMods(target)
                                val result = installOptimizationMods(File(target.getGameDir(), "mods"), loader, minecraft)
                                recordMods(target)
                                if (loader.isEmpty()) {
                                    result
                                } else {
                                    applyPhoneOptions(target.getGameDir())
                                    result + "\n\nНастройки графики выставлены под телефон."
                                }
                            }.getOrElse {
                                Logger.error(TAG, "Optimization failed", it)
                                "Не получилось скачать моды. Проверьте интернет и попробуйте ещё раз."
                            }
                        }
                        optimizing = false
                    }
                }
            ) {
                Text(if (optimizing) "Скачиваю…" else "Оптимизация", maxLines = 1, softWrap = false)
            }
        }

        // Карточки установленных версий
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            versions.forEach { item ->
                VersionTile(
                    text = item.getVersionName(),
                    selected = item == version,
                    onClick = { VersionsManager.saveVersion(item) }
                )
            }
            VersionTile(text = "+ Новая версия", selected = false, onClick = onNewVersion)
        }
    }

    // Средняя колонка: квест сверху, настройка и отчёт внизу
    Column(
        modifier = Modifier
            .width(170.dp)
            .fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.heightIn(max = 80.dp)) {
            TirNewYearExtras(version)
        }
        Spacer(modifier = Modifier.weight(1f))
        TirModTools(version)
        TirDaily(version)
        TirAutoSetup(version)
        TirBugReport(version)
    }
    }
}

@Composable
private fun InfoChip(
    text: String,
    highlighted: Boolean = false,
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (highlighted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Text(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            text = text,
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
private fun VersionTile(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.size(width = 104.dp, height = 64.dp),
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Box(
            modifier = Modifier.padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                maxLines = 2,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
private fun AccountAvatarRow(
    modifier: Modifier = Modifier,
    avatarSize: Dp = 48.dp,
    placeholderSize: Dp = 40.dp,
    textSpacer: Dp = 4.dp,
    refreshKey: Any? = null,
) {
    val account0 by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()
    val account = account0

    Row(
        modifier = modifier.padding(all = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (account != null) {
            PlayerFace(
                modifier = Modifier.padding(horizontal = 4.dp),
                account = account,
                avatarSize = avatarSize,
                refreshKey = refreshKey
            )
        } else {
            Icon(
                modifier = Modifier
                    .padding(start = 8.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                    .size(placeholderSize),
                painter = painterResource(R.drawable.ic_add),
                contentDescription = null
            )
        }

        Column(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(textSpacer)
        ) {
            Text(
                text = account?.username ?: stringResource(R.string.account_add_new_account),
                maxLines = 1,
                style = MaterialTheme.typography.titleSmall
            )
            if (account != null) {
                Text(
                    text = getAccountTypeName(account),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun VersionListMenu(
    show: Boolean,
    versions: List<Version>,
    menuAnchor: LayoutCoordinates?,
    version: Version?,
    onLaunchGame: (Version?) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val menuAnchorBounds = menuAnchor?.boundsInParent()
    val menuAnchorX = menuAnchorBounds?.left ?: 0f
    val menuAnchorHeight = menuAnchorBounds?.height ?: 0f

    DropdownMenu(
        expanded = show && menuAnchor != null && versions.isNotEmpty(),
        onDismissRequest = onDismissRequest,
        modifier = Modifier.width(260.dp),
        offset = DpOffset(
            x = with(LocalDensity.current) { menuAnchorX.toDp() },
            y = with(LocalDensity.current) { (-menuAnchorHeight).toDp() } - 8.dp
        ),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        versions.forEach { version0 ->
            DropdownMenuItem(
                text = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CommonVersionInfoLayout(
                            modifier = Modifier.weight(1f),
                            version = version0,
                            iconSize = 28.dp
                        )
                        IconButton(
                            onClick = {
                                onLaunchGame(version0)
                                onDismissRequest()
                            }
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_play_arrow_filled),
                                contentDescription = stringResource(R.string.main_launch_game),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                onClick = {
                    if (version == version0) return@DropdownMenuItem
                    VersionsManager.saveVersion(version0)
                    onDismissRequest()
                }
            )
        }
    }
}

@Composable
private fun Modifier.versionLayout(
    swapToVersionManage: () -> Unit,
    requestOpenVersionList: () -> Unit,
) = this
    .actionMenuDragExclusion()
    .combinedClickable(
        role = Role.Button,
        onClick = swapToVersionManage,
        onLongClick = requestOpenVersionList,
    )


@Composable
private fun VersionsContent(
    version: Version?,
    onLaunchGame: (Version?) -> Unit,
    toVersionManageScreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.height(IntrinsicSize.Max),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        var showList by remember { mutableStateOf(false) }
        var versionManagerRow by remember { mutableStateOf<LayoutCoordinates?>(null) }

        if (version == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .clickable(onClick = toVersionManageScreen)
                    .padding(all = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MarqueeText(
                    modifier = Modifier.weight(1f),
                    text = stringResource(R.string.versions_manage_no_versions),
                    style = MaterialTheme.typography.labelMedium,
                )

                Icon(
                    painter = painterResource(R.drawable.ic_arrow_right_rounded),
                    contentDescription = stringResource(R.string.versions_manage_install_new)
                )
            }
        } else {
            val versions by VersionsManager.versions.collectAsStateWithLifecycle()

            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 版本列表
                VersionListMenu(
                    show = showList,
                    versions = versions,
                    menuAnchor = versionManagerRow,
                    version = version,
                    onLaunchGame = onLaunchGame,
                    onDismissRequest = { showList = false },
                )

                // 版本名称/描述
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .versionLayout(
                            swapToVersionManage = toVersionManageScreen,
                            requestOpenVersionList = { showList = versions.isNotEmpty() }
                        )
                        .padding(horizontal = 8.dp, vertical = 12.dp)
                        .onGloballyPositioned { coordinates ->
                            versionManagerRow = coordinates
                        }
                ) {
                    MarqueeText(
                        text = version.getVersionName(),
                        style = MaterialTheme.typography.labelMedium,
                    )
                    if (version.isValid()) {
                        MarqueeText(
                            text = version.getVersionSummary(),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }

        }
    }
}

@Composable
private fun PetModelContent(
    dockedSide: ActionMenuSide,
    modifier: Modifier = Modifier,
) {
    val account by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()
    val refreshWardrobe by AccountsManager.refreshWardrobe.collectAsStateWithLifecycle()
    val skinRevision by AccountSkinStore.revision.collectAsStateWithLifecycle()

    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // 偏航角符号与停泊侧相反，让模型面向屏幕内容一侧
    val (yaw, lightAzimuth) = remember(dockedSide, isRtl) {
        fun sum(base: Float): Float {
            return ((if (dockedSide == ActionMenuSide.START) base else -base) * (if (isRtl) -1 else 1))
        }
        Math.toRadians(sum(35f).toDouble()).toFloat() to sum(20f)
    }

    var skin by remember { mutableStateOf<ResolvedAccountSkin?>(null) }
    LaunchedEffect(account, skinRevision) {
        skin = withContext(Dispatchers.IO) {
            runCatching { account?.let(AccountSkinStore::currentSkin) }
                .onFailure { Logger.error(TAG, "Failed to resolve the account skin", it) }
                .getOrNull()
        }
    }
    val armModel = skin?.model?.toArmModel()
    var capeBytes by remember { mutableStateOf<ByteArray?>(null) }
    LaunchedEffect(account, refreshWardrobe) {
        capeBytes = withContext(Dispatchers.IO) {
            account?.let {
                runCatching { AccountCapeStore.currentCape(it)?.bytes }
                    .onFailure { Logger.error(TAG, "Failed to resolve the account cape", it) }
                    .getOrNull()
            }
        }
    }

    PetModelView(
        modifier = modifier,
        skin = skin?.bytes,
        cape = capeBytes,
        arm = armModel,
        yaw = yaw,
        lightAzimuth = lightAzimuth,
        animation = PetAnimation.Idle,
        tapReaction = PetTapReaction.Interact,
        dragYaw = false
    )
}

@Composable
private fun ActionMenuContent(
    modifier: Modifier = Modifier,
    dockedSide: ActionMenuSide,
    onLaunchGame: (Version?) -> Unit,
    toAccountManageScreen: () -> Unit,
    toVersionManageScreen: () -> Unit,
    toVersionSettingsScreen: () -> Unit,
) {
    ConstraintLayout(
        modifier = Modifier
            .actionMenuDragAnchor()
            .guideNode(
                key = GuideKeys.Main.Step.CardDrag,
                holeShape = MaterialTheme.shapes.extraLarge,
            )
            .then(modifier)
    ) {
        val (versionLayout, petModel) = createRefs()

        PetModelContent(
            modifier = Modifier
                .fillMaxWidth()
                .constrainAs(petModel) {
                    start.linkTo(parent.start)
                    end.linkTo(parent.end)
                    top.linkTo(parent.top)
                    bottom.linkTo(anchor = versionLayout.top)
                    height = Dimension.fillToConstraints
                },
            dockedSide = dockedSide,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .constrainAs(versionLayout) {
                    bottom.linkTo(anchor = parent.bottom)
                },
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val accShape = rememberSettingsCardShape(CardPosition.Top)
            val bottomShape = rememberSettingsCardShape(CardPosition.Bottom)

            BackgroundCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .guideNode(
                        key = GuideKeys.Main.Step.Account,
                        holeShape = accShape,
                        preferSide = GuideSide.Below
                    ),
                shape = accShape,
                onClick = toAccountManageScreen,
            ) {
                AccountAvatarRow(
                    modifier = Modifier.fillMaxWidth(),
                    avatarSize = 38.dp,
                    placeholderSize = 34.dp,
                    textSpacer = 0.dp,
                )
            }

            val isRefreshing by VersionsManager.isRefreshing.collectAsStateWithLifecycle()
            val version0 by VersionsManager.currentVersion.collectAsStateWithLifecycle()
            val version = version0

            Row(
                modifier = Modifier
                    .height(IntrinsicSize.Min)
                    .fillMaxWidth()
                    .guideNode(
                        key = GuideKeys.Main.Step.VersionList,
                        holeShape = bottomShape,
                        preferSide = GuideSide.Above,
                    )
                    .alpha(
                        if (LocalGuideStep.current == GuideKeys.Main.Step.VersionList) 0f else 1f
                    ),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (isRefreshing) {
                    BackgroundCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = bottomShape,
                    ) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 26.dp)
                                .fillMaxWidth()
                        )
                    }
                } else {
                    // 版本图标
                    version?.let {
                        BackgroundCard(
                            modifier = Modifier.fillMaxHeight(),
                            shape = rememberSettingsCardShape(CardPosition.BottomStart),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .clickable(onClick = toVersionSettingsScreen)
                                    .padding(start = 12.dp, end = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CutoutBox(
                                    modifier = Modifier.size(38.dp),
                                    cutoutRadius = 20.dp,
                                    overlayAlignment = Alignment.BottomEnd,
                                    overlay = {
                                        Icon(
                                            modifier = Modifier.size(16.dp),
                                            painter = painterResource(R.drawable.ic_settings_filled),
                                            contentDescription = stringResource(R.string.versions_manage_settings)
                                        )
                                    }
                                ) {
                                    VersionIconImage(
                                        modifier = Modifier.fillMaxSize(),
                                        version = version,
                                    )
                                }
                            }
                        }
                    }

                    BackgroundCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        shape = if (version == null) {
                            bottomShape
                        } else {
                            rememberSettingsCardShape(CardPosition.BottomEnd)
                        },
                    ) {
                        VersionsContent(
                            modifier = Modifier.fillMaxWidth(),
                            version = version,
                            onLaunchGame = onLaunchGame,
                            toVersionManageScreen = toVersionManageScreen,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionMenu(
    isVisible: Boolean,
    dockedSide: ActionMenuSide,
    onLaunchGame: (Version?) -> Unit,
    swapDirection: AnimatedDirection,
    pickUpScale: () -> Float,
    modifier: Modifier = Modifier,
    toAccountManageScreen: () -> Unit = {},
    toVersionManageScreen: () -> Unit = {},
    toVersionSettingsScreen: () -> Unit = {}
) {
    val ctx = rememberAnimatedContext(isVisible = isVisible)

    ActionMenuContent(
        modifier = modifier
            .graphicsLayer {
                val scale = pickUpScale()
                scaleX = scale
                scaleY = scale
            }
            .animated(ctx, from = swapDirection),
        dockedSide = dockedSide,
        onLaunchGame = onLaunchGame,
        toAccountManageScreen = toAccountManageScreen,
        toVersionManageScreen = toVersionManageScreen,
        toVersionSettingsScreen = toVersionSettingsScreen,
    )
}

// TIRlauncher: новогодний ивент, с 20 декабря по 2 января

private fun isNewYearEvent(): Boolean {
    val now = java.util.Calendar.getInstance()
    val month = now.get(java.util.Calendar.MONTH)
    val day = now.get(java.util.Calendar.DAY_OF_MONTH)
    return month == java.util.Calendar.DECEMBER && day >= 20 ||
            month == java.util.Calendar.JANUARY && day <= 2
}

@Composable
private fun TirNewYearCard() {
    if (!isNewYearEvent()) return

    var now by remember { mutableStateOf(java.util.Calendar.getInstance()) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1000)
            now = java.util.Calendar.getInstance()
        }
    }

    val text = if (now.get(java.util.Calendar.MONTH) == java.util.Calendar.DECEMBER) {
        val year = now.get(java.util.Calendar.YEAR) + 1
        val newYear = java.util.Calendar.getInstance().apply {
            clear()
            set(year, java.util.Calendar.JANUARY, 1)
        }
        val seconds = (newYear.timeInMillis - now.timeInMillis) / 1000
        "🎄 До $year: ${seconds / 86400} д ${seconds / 3600 % 24} ч " +
                "${seconds / 60 % 60} мин ${seconds % 60} с"
    } else {
        "🎉 С Новым ${now.get(java.util.Calendar.YEAR)} годом! TIRlauncher поздравляет тебя"
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Text(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            text = text,
            style = MaterialTheme.typography.labelMedium
        )
    }
}

/** Падающий снег поверх экрана, нажатиям не мешает */
@Composable
private fun Modifier.tirSnow(): Modifier {
    if (!remember { isNewYearEvent() }) return this

    var time by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = androidx.compose.runtime.withFrameNanos { it }
        while (true) {
            androidx.compose.runtime.withFrameNanos { time = (it - start) / 1_000_000_000f }
        }
    }
    val flakes = remember {
        val random = java.util.Random(2027)
        List(60) { floatArrayOf(random.nextFloat(), random.nextFloat(), random.nextFloat()) }
    }

    return drawWithContent {
        drawContent()
        flakes.forEach { (x, y, scale) ->
            val fall = (y + time * (0.04f + scale * 0.07f)) % 1f
            val sway = kotlin.math.sin(time + x * 20f) * 8.dp.toPx()
            drawCircle(
                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.35f + scale * 0.4f),
                radius = (1f + scale * 2f).dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(x * size.width + sway, fall * size.height)
            )
        }
    }
}

// TIRlauncher: установка модов для повышения FPS с Modrinth

private class ModFile(val project: String, val name: String, val url: String, val sha1: String)

private fun modrinth(path: String, body: String? = null): String {
    val connection = URL("https://api.modrinth.com/v2/$path").openConnection() as HttpURLConnection
    connection.connectTimeout = 15000
    connection.readTimeout = 30000
    connection.setRequestProperty("User-Agent", "TIRlauncher")
    if (body != null) {
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json")
        connection.outputStream.use { it.write(body.toByteArray()) }
    }
    return connection.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
}

private fun sha1Of(file: File): String = MessageDigest.getInstance("SHA-1")
    .digest(file.readBytes())
    .joinToString("") { "%02x".format(it) }

internal fun installOptimizationMods(
    modsDir: File,
    loader: String,
    minecraft: String,
    custom: List<String>? = null
): String {
    val wanted = custom ?: when (loader) {
        "fabric", "quilt", "neoforge" -> listOf(
            "sodium", "lithium", "ferrite-core", "immediatelyfast", "entityculling", "modernfix",
            "sodium-extra", "reeses-sodium-options", "moreculling", "dynamic-fps", "badoptimizations",
            "ebe", "clumps", "krypton", "fastquit", "noisium", "ksyxis", "debugify"
        )
        "forge" -> listOf("embeddium", "ferrite-core", "immediatelyfast", "entityculling", "modernfix")
        else -> return "Для оптимизации нужна версия с Fabric, Quilt, NeoForge или Forge. Установите её через «+ Новая версия»."
    }
    modsDir.mkdirs()

    val jars = modsDir.listFiles()
        ?.filter { it.isFile && (it.name.endsWith(".jar") || it.name.endsWith(".disabled")) }
        .orEmpty()
    if (jars.any { it.name.contains("optifine", true) || it.name.contains("optifabric", true) }) {
        return "У вас установлен OptiFine, он конфликтует с этими модами. Ничего не изменено."
    }

    // Что уже стоит и с чем оно несовместимо
    val installed = mutableSetOf<String>()
    val blocked = mutableSetOf<String>()
    if (jars.isNotEmpty()) {
        val body = JSONObject()
            .put("algorithm", "sha1")
            .put("hashes", JSONArray(jars.map { sha1Of(it) }))
        val found = JSONObject(modrinth("version_files", body.toString()))
        found.keys().forEach { key ->
            val info = found.getJSONObject(key)
            installed += info.getString("project_id")
            val deps = info.getJSONArray("dependencies")
            for (i in 0 until deps.length()) {
                val dep = deps.getJSONObject(i)
                if (dep.getString("dependency_type") == "incompatible" && !dep.isNull("project_id")) {
                    blocked += dep.getString("project_id")
                }
            }
        }
    }

    val loaders = if (loader == "quilt") "[\"quilt\",\"fabric\"]" else "[\"$loader\"]"
    val query = "loaders=" + URLEncoder.encode(loaders, "UTF-8") +
            "&game_versions=" + URLEncoder.encode("[\"$minecraft\"]", "UTF-8")

    // Добавляет мод и его зависимости в план. false, если мод поставить нельзя
    fun plan(project: String, files: MutableMap<String, ModFile>): Boolean {
        if (project in installed || project in files) return true
        val versions = JSONArray(modrinth("project/$project/version?$query"))
        if (versions.length() == 0) return false
        val all = (0 until versions.length()).map { versions.getJSONObject(it) }
        val best = all.firstOrNull { it.getString("version_type") == "release" } ?: all.first()
        val id = best.getString("project_id")
        if (id in installed || id in files) return true
        if (id in blocked) return false

        val list = best.getJSONArray("files")
        val items = (0 until list.length()).map { list.getJSONObject(it) }
        val file = items.firstOrNull { it.getBoolean("primary") } ?: items.first()
        files[id] = ModFile(
            project = id,
            name = File(file.getString("filename")).name,
            url = file.getString("url"),
            sha1 = file.getJSONObject("hashes").getString("sha1")
        )

        val deps = best.getJSONArray("dependencies")
        for (i in 0 until deps.length()) {
            val dep = deps.getJSONObject(i)
            if (dep.isNull("project_id")) continue
            val other = dep.getString("project_id")
            when (dep.getString("dependency_type")) {
                "required" -> if (!plan(other, files)) return false
                "incompatible" -> if (other in installed || other in files) return false
            }
        }
        return true
    }

    val planned = linkedMapOf<String, ModFile>()
    val skipped = mutableListOf<String>()
    wanted.forEach { slug ->
        // Копия мода не с Modrinth: определяем по имени файла
        val prefix = slug.replace("-", "")
        val hasCopy = jars.any { it.name.lowercase().replace("-", "").startsWith(prefix) }
        if (!hasCopy) {
            val attempt = LinkedHashMap(planned)
            val ok = try {
                plan(slug, attempt)
            } catch (_: java.io.FileNotFoundException) {
                false // такого проекта нет на Modrinth
            }
            if (ok) planned.putAll(attempt) else skipped += slug
        }
    }

    planned.values.forEach { mod ->
        val part = File(modsDir, mod.name + ".part")
        try {
            val connection = URL(mod.url).openConnection() as HttpURLConnection
            connection.connectTimeout = 15000
            connection.readTimeout = 30000
            connection.setRequestProperty("User-Agent", "TIRlauncher")
            connection.inputStream.use { input -> part.outputStream().use { input.copyTo(it) } }
            check(sha1Of(part) == mod.sha1) { "Checksum mismatch: ${mod.name}" }
            check(part.renameTo(File(modsDir, mod.name))) { "Cannot save: ${mod.name}" }
        } finally {
            part.delete()
        }
    }

    val result = StringBuilder()
    if (planned.isEmpty()) result.append("Новые моды не установлены.")
    else result.append("Установлено:\n").append(planned.values.joinToString("\n") { it.name })
    if (skipped.isNotEmpty()) {
        result.append("\n\nНе подошли для этой версии: ").append(skipped.joinToString())
    }
    return result.toString()
}
