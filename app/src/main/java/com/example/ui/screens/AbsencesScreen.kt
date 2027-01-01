package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.api.AbsenceRecord
import com.example.api.AbsenceStanding
import com.example.api.Enrollment
import com.example.api.ModuleAbsenceGroup
import com.example.R
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.ui.components.Daraja3DIconBadge
import com.example.ui.components.Daraja3DPngIcon
import com.example.ui.components.DarajaClayStyle
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.viewmodel.DarajaUiState
import com.example.viewmodel.HistoricalYearSnapshot
import java.util.Locale

private enum class AbsenceFilter {
    ALL,
    UNJUSTIFIED,
    JUSTIFIED,
    EXCLUSIONS
}

private val CoralTop = Color(0xFFF97316)
private val CoralBottom = Color(0xFFDC2626)
private val OceanTop = Color(0xFF38BDF8)
private val OceanBottom = Color(0xFF1D4ED8)
private val EmeraldTop = Color(0xFF34D399)
private val EmeraldBottom = Color(0xFF047857)
private val AmberTop = Color(0xFFFBBF24)
private val AmberBottom = Color(0xFFB45309)
private val RoseTop = Color(0xFFFB7185)
private val RoseBottom = Color(0xFFBE123C)

/**
 * Absences & Exclusions screen hosted inside MainActivity's single scrollable column.
 * Uses plain Column + forEach (no nested LazyColumn / inner verticalScroll / weight(1f) on root).
 */
@Composable
fun AbsencesScreen(
    uiState: DarajaUiState,
    onLoadHistoricalAbsences: suspend (Enrollment) -> HistoricalYearSnapshot = { HistoricalYearSnapshot(it) },
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current
    var selectedFilter by rememberSaveable { mutableStateOf(AbsenceFilter.ALL) }
    var yearMenuExpanded by remember { mutableStateOf(false) }
    val expandedModules = remember { mutableStateMapOf<String, Boolean>() }

    val currentEnrollmentId = uiState.selectedEnrollment?.id
    var viewingEnrollmentId by remember(currentEnrollmentId) { mutableStateOf(currentEnrollmentId) }
    val activeEnrollment = remember(uiState.enrollments, viewingEnrollmentId, uiState.selectedEnrollment) {
        uiState.enrollments.firstOrNull { it.id == viewingEnrollmentId } ?: uiState.selectedEnrollment
    }
    val isHistoricalYear = activeEnrollment != null && activeEnrollment.id != currentEnrollmentId
    var historicalSnapshot by remember { mutableStateOf<HistoricalYearSnapshot?>(null) }
    var isLoadingHistorical by remember { mutableStateOf(false) }
    var historicalRefreshTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(activeEnrollment?.id, currentEnrollmentId, historicalRefreshTick) {
        val target = activeEnrollment
        if (target == null || target.id == currentEnrollmentId) {
            historicalSnapshot = null
            isLoadingHistorical = false
        } else {
            isLoadingHistorical = true
            historicalSnapshot = null
            val loaded = onLoadHistoricalAbsences(target)
            if (activeEnrollment?.id == target.id) {
                historicalSnapshot = loaded
                isLoadingHistorical = false
            }
        }
    }

    val snap = if (isHistoricalYear) historicalSnapshot?.takeIf { it.enrollment.id == activeEnrollment?.id } else null
    val displayedRecords = if (isHistoricalYear) snap?.absenceRecords.orEmpty() else uiState.absenceRecords
    val displayedLoading = if (isHistoricalYear) isLoadingHistorical else uiState.isAbsencesLoading
    val displayedLastSyncedIso = if (isHistoricalYear) snap?.absencesLastSyncedIso else uiState.absencesLastSyncedIso
    val displayedStaleOffline = if (isHistoricalYear) (snap?.isAbsencesStaleOffline == true) else uiState.isAbsencesStaleOffline
    val displayedEndpointMissing = if (isHistoricalYear) (snap?.absencesServerEndpointMissing == true) else uiState.absencesServerEndpointMissing
    val displayedErrorMessage = if (isHistoricalYear) snap?.absencesErrorMessage else uiState.absencesErrorMessage
    val triggerRefresh: () -> Unit = {
        if (isHistoricalYear) historicalRefreshTick++ else onRefresh()
    }

    val groupedModules = remember(displayedRecords) {
        buildModuleAbsenceGroups(displayedRecords)
    }

    val totalAbsences = remember(groupedModules) {
        groupedModules.sumOf { it.totalCount }
    }
    val justifiedAbsences = remember(groupedModules) {
        groupedModules.sumOf { it.justifiedCount }
    }
    val unjustifiedAbsences = remember(groupedModules) {
        groupedModules.sumOf { it.unjustifiedCount }
    }
    val excludedModulesCount = remember(groupedModules) {
        groupedModules.count { it.standing == AbsenceStanding.EXCLUDED }
    }

    val filteredGroups = remember(groupedModules, selectedFilter) {
        when (selectedFilter) {
            AbsenceFilter.ALL -> groupedModules
            AbsenceFilter.UNJUSTIFIED -> groupedModules.mapNotNull { group ->
                val rows = group.records.filter { !it.justified && !it.isExclusionOnly }
                if (rows.isEmpty()) null else group.copy(records = rows)
            }
            AbsenceFilter.JUSTIFIED -> groupedModules.mapNotNull { group ->
                val rows = group.records.filter { it.justified && !it.isExclusionOnly }
                if (rows.isEmpty()) null else group.copy(records = rows)
            }
            AbsenceFilter.EXCLUSIONS -> groupedModules.filter {
                it.standing == AbsenceStanding.EXCLUDED || it.standing == AbsenceStanding.WARNING
            }
        }
    }

    val screenTitle = when (lang) {
        AppLanguage.ARABIC -> "الغيابات والإقصاءات"
        AppLanguage.FRENCH -> "Absences & Exclusions"
        AppLanguage.ENGLISH -> "Absences & Exclusions"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("absences_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Top Header with Back Button, Coral/Amber 3D Badge, Title, and Refresh Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("absences_back_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surface)
                        .border(BorderStroke(1.dp, palette.border), RoundedCornerShape(14.dp))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = when (lang) {
                            AppLanguage.ARABIC -> "رجوع"
                            AppLanguage.FRENCH -> "Retour"
                            AppLanguage.ENGLISH -> "Back"
                        },
                        tint = palette.ink,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Daraja3DPngIcon(
                resId = R.drawable.ic_3d_absences,
                size = 46.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = screenTitle,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp
                    ),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = activeEnrollment?.anneeAcademiqueCode?.takeIf { it.isNotBlank() }?.let {
                    when (lang) {
                        AppLanguage.ARABIC -> "السنة الجامعية ${BidiText.ltr(it)}"
                        AppLanguage.FRENCH -> "Année ${BidiText.ltr(it)}"
                        AppLanguage.ENGLISH -> "Academic Year ${BidiText.ltr(it)}"
                    }
                } ?: when (lang) {
                    AppLanguage.ARABIC -> "بيانات رسمية مباشرة من PROGRES"
                    AppLanguage.FRENCH -> "Données officielles PROGRES"
                    AppLanguage.ENGLISH -> "Live official PROGRES data"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = triggerRefresh,
                enabled = !displayedLoading,
                modifier = Modifier.testTag("absences_refresh_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.greenSoft)
                        .border(BorderStroke(1.dp, palette.border), RoundedCornerShape(14.dp))
                ) {
                    if (displayedLoading) {
                        CircularProgressIndicator(
                            strokeWidth = 2.2.dp,
                            color = palette.green,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = when (lang) {
                                AppLanguage.ARABIC -> "تحديث"
                                AppLanguage.FRENCH -> "Actualiser"
                                AppLanguage.ENGLISH -> "Refresh"
                            },
                            tint = palette.green,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }

        // Optional Academic Year Selector Pill (only if multiple enrollments exist)
        if (uiState.enrollments.size > 1) {
            Box(modifier = Modifier.fillMaxWidth()) {
                val activeYear = activeEnrollment?.let { enr ->
                    val level = if (lang == AppLanguage.ARABIC) {
                        enr.niveauLibelleLongAr?.takeIf { it.isNotBlank() } ?: enr.niveauLibelleLongLt
                    } else {
                        enr.niveauLibelleLongLt
                    }
                    "${enr.anneeAcademiqueCode} · $level"
                } ?: when (lang) {
                    AppLanguage.ARABIC -> "اختر السنة الجامعية"
                    AppLanguage.FRENCH -> "Choisir l'année"
                    AppLanguage.ENGLISH -> "Select year"
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable { yearMenuExpanded = true }
                        .testTag("absences_year_selector")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = palette.green,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = BidiText.auto(activeYear),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = palette.muted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = yearMenuExpanded,
                    onDismissRequest = { yearMenuExpanded = false }
                ) {
                    uiState.enrollments.forEach { enrollment ->
                        val label = "${enrollment.anneeAcademiqueCode} — ${
                            if (lang == AppLanguage.ARABIC) {
                                enrollment.niveauLibelleLongAr?.takeIf { it.isNotBlank() } ?: enrollment.niveauLibelleLongLt
                            } else {
                                enrollment.niveauLibelleLongLt
                            }
                        }"
                        val isSelected = enrollment.id == activeEnrollment?.id
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = BidiText.auto(label),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Medium
                                        }
                                    ),
                                    color = if (isSelected) {
                                        palette.green
                                    } else {
                                        palette.ink
                                    }
                                )
                            },
                            onClick = {
                                yearMenuExpanded = false
                                viewingEnrollmentId = enrollment.id
                            }
                        )
                    }
                }
            }
        }

        if (isHistoricalYear && activeEnrollment != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.amberBg,
                border = BorderStroke(1.dp, palette.amberFg.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HistoryEdu,
                        contentDescription = null,
                        tint = palette.amberFg,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "عرض أرشيف: ${BidiText.ltr(activeEnrollment.anneeAcademiqueCode)} — لا يؤثر على تسجيلك الحالي"
                            AppLanguage.FRENCH -> "Archive : ${BidiText.ltr(activeEnrollment.anneeAcademiqueCode)} — n'affecte pas votre inscription actuelle"
                            AppLanguage.ENGLISH -> "Viewing archive: ${BidiText.ltr(activeEnrollment.anneeAcademiqueCode)} — does not affect your current enrollment"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.amberFg
                    )
                }
            }
        }

        // Offline / Last Updated Pill
        if (displayedStaleOffline || displayedLastSyncedIso != null) {
            val formattedTime = formatSyncTimestamp(displayedLastSyncedIso)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (displayedStaleOffline) palette.pendingBg else palette.greenSoft,
                border = BorderStroke(
                    1.dp,
                    if (displayedStaleOffline) palette.pendingFg.copy(alpha = 0.28f)
                    else palette.green.copy(alpha = 0.22f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (displayedStaleOffline) Icons.Rounded.CloudOff else Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = if (displayedStaleOffline) palette.pendingFg else palette.green,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = when {
                            displayedStaleOffline && formattedTime != null -> when (lang) {
                                AppLanguage.ARABIC -> "وضع عدم الاتصال · آخر تحديث محفوظ: ${BidiText.ltr(formattedTime)}"
                                AppLanguage.FRENCH -> "Hors ligne · Dernière synchro : ${BidiText.ltr(formattedTime)}"
                                AppLanguage.ENGLISH -> "Offline cache · Last updated: ${BidiText.ltr(formattedTime)}"
                            }
                            displayedStaleOffline -> when (lang) {
                                AppLanguage.ARABIC -> "تعرض بيانات محفوظة محلياً (غير متصل)"
                                AppLanguage.FRENCH -> "Affichage des données locales (hors ligne)"
                                AppLanguage.ENGLISH -> "Showing cached local data (offline)"
                            }
                            formattedTime != null -> when (lang) {
                                AppLanguage.ARABIC -> "آخر تحديث: ${BidiText.ltr(formattedTime)}"
                                AppLanguage.FRENCH -> "Dernière mise à jour : ${BidiText.ltr(formattedTime)}"
                                AppLanguage.ENGLISH -> "Last updated: ${BidiText.ltr(formattedTime)}"
                            }
                            else -> ""
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (displayedStaleOffline) palette.pendingFg else palette.green,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 2. Compact 2×2 Summary Grid with Soft-3D Colorful Icon Badges
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AbsenceStatCard(
                    label = when (lang) {
                        AppLanguage.ARABIC -> "إجمالي الغيابات"
                        AppLanguage.FRENCH -> "Total absences"
                        AppLanguage.ENGLISH -> "Total Absences"
                    },
                    value = totalAbsences.toString(),
                    icon = Icons.Rounded.CalendarToday,
                    topColor = OceanTop,
                    bottomColor = OceanBottom,
                    modifier = Modifier.weight(1f),
                    testTag = "absence_stat_total"
                )
                AbsenceStatCard(
                    label = when (lang) {
                        AppLanguage.ARABIC -> "المبرّرة"
                        AppLanguage.FRENCH -> "Justifiées"
                        AppLanguage.ENGLISH -> "Justified"
                    },
                    value = justifiedAbsences.toString(),
                    icon = Icons.Rounded.VerifiedUser,
                    topColor = EmeraldTop,
                    bottomColor = EmeraldBottom,
                    modifier = Modifier.weight(1f),
                    testTag = "absence_stat_justified"
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AbsenceStatCard(
                    label = when (lang) {
                        AppLanguage.ARABIC -> "غير المبرّرة"
                        AppLanguage.FRENCH -> "Non justifiées"
                        AppLanguage.ENGLISH -> "Unjustified"
                    },
                    value = unjustifiedAbsences.toString(),
                    icon = Icons.Rounded.WarningAmber,
                    topColor = AmberTop,
                    bottomColor = AmberBottom,
                    modifier = Modifier.weight(1f),
                    testTag = "absence_stat_unjustified"
                )
                AbsenceStatCard(
                    label = when (lang) {
                        AppLanguage.ARABIC -> "المقاييس المقصاة"
                        AppLanguage.FRENCH -> "Modules exclus"
                        AppLanguage.ENGLISH -> "Excluded Modules"
                    },
                    value = excludedModulesCount.toString(),
                    icon = Icons.Rounded.Block,
                    topColor = RoseTop,
                    bottomColor = RoseBottom,
                    modifier = Modifier.weight(1f),
                    testTag = "absence_stat_excluded"
                )
            }
        }

        // 3. Filter Pill Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val filters = listOf(
                AbsenceFilter.ALL to when (lang) {
                    AppLanguage.ARABIC -> "الكل"
                    AppLanguage.FRENCH -> "Tout"
                    AppLanguage.ENGLISH -> "All"
                },
                AbsenceFilter.UNJUSTIFIED to when (lang) {
                    AppLanguage.ARABIC -> "غير مبرّرة"
                    AppLanguage.FRENCH -> "Non justifiées"
                    AppLanguage.ENGLISH -> "Unjustified"
                },
                AbsenceFilter.JUSTIFIED to when (lang) {
                    AppLanguage.ARABIC -> "مبرّرة"
                    AppLanguage.FRENCH -> "Justifiées"
                    AppLanguage.ENGLISH -> "Justified"
                },
                AbsenceFilter.EXCLUSIONS to when (lang) {
                    AppLanguage.ARABIC -> "الإقصاءات"
                    AppLanguage.FRENCH -> "Exclusions"
                    AppLanguage.ENGLISH -> "Exclusions"
                }
            )
            filters.forEach { (filter, label) ->
                val isSelected = selectedFilter == filter
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isSelected) palette.green else palette.surface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSelected) palette.green else palette.border
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable { selectedFilter = filter }
                        .testTag("absence_filter_${filter.name.lowercase(Locale.ROOT)}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            color = if (isSelected) Color.White else palette.ink,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 4. Content States: Loading / Error / Empty / Grouped Module Cards
        when {
            displayedLoading && groupedModules.isEmpty() -> {
                GlassCard(
                    cornerRadius = 22.dp,
                    contentPadding = 24.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = palette.green, strokeWidth = 3.dp)
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "جاري جلب سجل الغيابات والإقصاءات من PROGRES..."
                                AppLanguage.FRENCH -> "Chargement des absences depuis PROGRES..."
                                AppLanguage.ENGLISH -> "Fetching absences & exclusions from PROGRES..."
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.muted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            !displayedErrorMessage.isNullOrBlank() && groupedModules.isEmpty() -> {
                GlassCard(
                    cornerRadius = 22.dp,
                    contentPadding = 22.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("absences_error_state")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Daraja3DIconBadge(
                            icon = Icons.Rounded.CloudOff,
                            style = DarajaClayStyle.SILVER_CLAY,
                            size = 54.dp,
                            cornerRadius = 18.dp,
                            iconSize = 27.dp
                        )
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "لا توجد بيانات محفوظة حالياً"
                                AppLanguage.FRENCH -> "Aucune donnée locale disponible"
                                AppLanguage.ENGLISH -> "No cached data available"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = displayedErrorMessage,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = palette.muted,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = triggerRefresh,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.green,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("absences_retry_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "إعادة المحاولة"
                                    AppLanguage.FRENCH -> "Réessayer"
                                    AppLanguage.ENGLISH -> "Retry"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            groupedModules.isEmpty() -> {
                GlassCard(
                    cornerRadius = 22.dp,
                    contentPadding = 24.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("absences_clean_empty_state")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Daraja3DIconBadge(
                            icon = Icons.Rounded.VerifiedUser,
                            style = DarajaClayStyle.EMERALD_CLAY,
                            size = 56.dp,
                            cornerRadius = 18.dp,
                            iconSize = 28.dp
                        )
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "سجلك نظيف تماماً! لا توجد غيابات أو إقصاءات مسجلة."
                                AppLanguage.FRENCH -> "Votre dossier est propre ! Aucune absence ni exclusion enregistrée."
                                AppLanguage.ENGLISH -> "Your record is spotless! No absences or exclusions recorded."
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (displayedEndpointMissing) {
                                when (lang) {
                                    AppLanguage.ARABIC -> "لم ينشر خادم جامعتك قائمة غيابات رقمية لهذه السنة حتى الآن."
                                    AppLanguage.FRENCH -> "Le serveur de votre université n'a pas encore publié d'absences pour cette année."
                                    AppLanguage.ENGLISH -> "Your university server has not published absence records for this year yet."
                                }
                            } else {
                                when (lang) {
                                    AppLanguage.ARABIC -> "استمر في المواظبة، وسيتم تحديث القائمة تلقائياً فور تسجيل أي جديد."
                                    AppLanguage.FRENCH -> "La liste sera mise à jour dès qu'une nouvelle absence est enregistrée."
                                    AppLanguage.ENGLISH -> "This list updates automatically whenever new records are published."
                                }
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = palette.muted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            filteredGroups.isEmpty() -> {
                GlassCard(
                    cornerRadius = 22.dp,
                    contentPadding = 22.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Daraja3DIconBadge(
                            icon = Icons.Rounded.CheckCircle,
                            style = DarajaClayStyle.EMERALD_CLAY,
                            size = 48.dp,
                            cornerRadius = 16.dp,
                            iconSize = 24.dp
                        )
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "لا توجد عناصر ضمن هذا التصنيف"
                                AppLanguage.FRENCH -> "Aucun élément dans cette catégorie"
                                AppLanguage.ENGLISH -> "No items in this filter"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    filteredGroups.forEach { group ->
                        val isExpanded = expandedModules[group.key] == true
                        ModuleAbsenceCard(
                            group = group,
                            isExpanded = isExpanded,
                            lang = lang,
                            onToggleExpand = {
                                expandedModules[group.key] = !isExpanded
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AbsenceStatCard(
    label: String,
    value: String,
    icon: ImageVector,
    topColor: Color,
    bottomColor: Color,
    modifier: Modifier = Modifier,
    testTag: String
) {
    val palette = LocalDarajaPalette.current
    GlassCard(
        cornerRadius = 22.dp,
        contentPadding = 14.dp,
        modifier = modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Daraja3DIconBadge(
                icon = icon,
                style = when {
                    icon == Icons.Rounded.VerifiedUser -> DarajaClayStyle.EMERALD_CLAY
                    icon == Icons.Rounded.CalendarToday -> DarajaClayStyle.MINT_TEAL_CLAY
                    else -> DarajaClayStyle.SILVER_CLAY
                },
                size = 44.dp,
                cornerRadius = 14.dp,
                iconSize = 22.dp,
                elevation = 6.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = BidiText.ltr(value),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp
                    ),
                    color = palette.ink,
                    maxLines = 1
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ModuleAbsenceCard(
    group: ModuleAbsenceGroup,
    isExpanded: Boolean,
    lang: AppLanguage,
    onToggleExpand: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val moduleTitle = if (lang == AppLanguage.ARABIC) {
        group.moduleNameAr.takeIf { it.isNotBlank() && it != "—" } ?: group.moduleNameFr
    } else {
        group.moduleNameFr.takeIf { it.isNotBlank() && it != "—" } ?: group.moduleNameAr
    }

    val (standingLabel, standingFg, standingBg) = when (group.standing) {
        AbsenceStanding.NORMAL -> Triple(
            when (lang) {
                AppLanguage.ARABIC -> "سليم"
                AppLanguage.FRENCH -> "Normal"
                AppLanguage.ENGLISH -> "Normal"
            },
            palette.validatedFg,
            palette.validatedBg
        )
        AbsenceStanding.WARNING -> Triple(
            when (lang) {
                AppLanguage.ARABIC -> "إنذار"
                AppLanguage.FRENCH -> "Avertissement"
                AppLanguage.ENGLISH -> "Warning"
            },
            palette.pendingFg,
            palette.pendingBg
        )
        AbsenceStanding.EXCLUDED -> Triple(
            when (lang) {
                AppLanguage.ARABIC -> "مقصى"
                AppLanguage.FRENCH -> "Exclu"
                AppLanguage.ENGLISH -> "Excluded"
            },
            palette.danger,
            palette.dangerSoft
        )
    }

    val accentTop = when (group.standing) {
        AbsenceStanding.NORMAL -> OceanTop
        AbsenceStanding.WARNING -> AmberTop
        AbsenceStanding.EXCLUDED -> RoseTop
    }
    val accentBottom = when (group.standing) {
        AbsenceStanding.NORMAL -> OceanBottom
        AbsenceStanding.WARNING -> AmberBottom
        AbsenceStanding.EXCLUDED -> RoseBottom
    }
    val accentIcon = when (group.standing) {
        AbsenceStanding.NORMAL -> Icons.Rounded.CalendarToday
        AbsenceStanding.WARNING -> Icons.Rounded.WarningAmber
        AbsenceStanding.EXCLUDED -> Icons.Rounded.Block
    }

    GlassCard(
        cornerRadius = 22.dp,
        contentPadding = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("absence_module_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 15.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Daraja3DIconBadge(
                    icon = accentIcon,
                    style = when (group.standing) {
                        AbsenceStanding.NORMAL -> DarajaClayStyle.MINT_TEAL_CLAY
                        AbsenceStanding.WARNING -> DarajaClayStyle.SILVER_CLAY
                        AbsenceStanding.EXCLUDED -> DarajaClayStyle.EMERALD_CLAY
                    },
                    size = 42.dp,
                    cornerRadius = 14.dp,
                    iconSize = 21.dp,
                    elevation = 5.dp
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = BidiText.auto(moduleTitle),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        ),
                        color = palette.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (group.sessionTypes.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.greenSoft
                            ) {
                                Text(
                                    text = group.sessionTypes.joinToString(" / ") { formatSessionType(it, lang) },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.green,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    maxLines = 1
                                )
                            }
                        }

                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "${group.totalCount} غياب"
                                AppLanguage.FRENCH -> "${group.totalCount} abs."
                                AppLanguage.ENGLISH -> "${group.totalCount} abs."
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.muted
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = standingBg
                    ) {
                        Text(
                            text = standingLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = standingFg,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = palette.muted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 15.dp, end = 15.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(thickness = 1.dp, color = palette.border)
                    Spacer(modifier = Modifier.height(2.dp))

                    if (!group.exclusionNote.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.dangerSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = BidiText.auto(group.exclusionNote),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.danger,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                            )
                        }
                    }

                    group.records.forEach { rec ->
                        AbsenceDetailRow(record = rec, lang = lang)
                    }
                }
            }
        }
    }
}

@Composable
private fun AbsenceDetailRow(
    record: AbsenceRecord,
    lang: AppLanguage
) {
    val palette = LocalDarajaPalette.current
    val chipText = when {
        record.isExclusionOnly -> when (lang) {
            AppLanguage.ARABIC -> "إقصاء"
            AppLanguage.FRENCH -> "Exclusion"
            AppLanguage.ENGLISH -> "Exclusion"
        }
        record.justified -> when (lang) {
            AppLanguage.ARABIC -> "مبرّر"
            AppLanguage.FRENCH -> "Justifiée"
            AppLanguage.ENGLISH -> "Justified"
        }
        else -> when (lang) {
            AppLanguage.ARABIC -> "غير مبرّر"
            AppLanguage.FRENCH -> "Non justifiée"
            AppLanguage.ENGLISH -> "Unjustified"
        }
    }
    val chipFg = when {
        record.isExclusionOnly -> palette.danger
        record.justified -> palette.validatedFg
        else -> palette.pendingFg
    }
    val chipBg = when {
        record.isExclusionOnly -> palette.dangerSoft
        record.justified -> palette.validatedBg
        else -> palette.pendingBg
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.surface2,
        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    val dateLabel = record.date?.let { BidiText.ltr(it) } ?: when (lang) {
                        AppLanguage.ARABIC -> "تاريخ غير محدد"
                        AppLanguage.FRENCH -> "Date non précisée"
                        AppLanguage.ENGLISH -> "Date unavailable"
                    }
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink
                    )
                    if (!record.time.isNullOrBlank()) {
                        Text(
                            text = BidiText.ltr(record.time),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.muted
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = chipBg
                ) {
                    Text(
                        text = chipText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = chipFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!record.sessionType.isNullOrBlank()) {
                    Text(
                        text = formatSessionType(record.sessionType, lang),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.green
                    )
                }
                if (record.countWeight > 1) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "(${record.countWeight} غيابات مسجلة)"
                            AppLanguage.FRENCH -> "(${record.countWeight} absences)"
                            AppLanguage.ENGLISH -> "(${record.countWeight} absences)"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.muted
                    )
                }
            }

            val note = record.reason ?: record.exclusionNote
            if (!note.isNullOrBlank()) {
                Text(
                    text = BidiText.auto(note),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = palette.muted
                )
            }
        }
    }
}

private fun buildModuleAbsenceGroups(records: List<AbsenceRecord>): List<ModuleAbsenceGroup> {
    if (records.isEmpty()) return emptyList()
    return records
        .groupBy { rec ->
            val raw = rec.moduleNameFr.takeIf { it.isNotBlank() && it != "—" }
                ?: rec.moduleNameAr.takeIf { it.isNotBlank() }
                ?: "unknown"
            raw.trim().lowercase(Locale.ROOT)
        }
        .map { (key, list) ->
            val first = list.first()
            val absenceRows = list.filter { !it.isExclusionOnly }
            val total = absenceRows.sumOf { it.countWeight.coerceAtLeast(1) }
            val justified = absenceRows.filter { it.justified }.sumOf { it.countWeight.coerceAtLeast(1) }
            val unjustified = (total - justified).coerceAtLeast(0)
            val types = list.mapNotNull { it.sessionType?.trim()?.takeIf { t -> t.isNotEmpty() } }.distinct()
            val hasExplicitExcluded = list.any { it.standing == AbsenceStanding.EXCLUDED }
            val hasExplicitWarning = list.any { it.standing == AbsenceStanding.WARNING }
            val standing = when {
                hasExplicitExcluded -> AbsenceStanding.EXCLUDED
                hasExplicitWarning || unjustified >= 2 -> AbsenceStanding.WARNING
                else -> AbsenceStanding.NORMAL
            }
            val exclusionNote = list.firstNotNullOfOrNull { it.exclusionNote?.takeIf { n -> n.isNotBlank() } }
            ModuleAbsenceGroup(
                key = key,
                moduleNameFr = first.moduleNameFr,
                moduleNameAr = first.moduleNameAr,
                sessionTypes = types,
                records = list.sortedByDescending { it.date.orEmpty() },
                totalCount = total,
                justifiedCount = justified,
                unjustifiedCount = unjustified,
                standing = standing,
                exclusionNote = exclusionNote
            )
        }
        .sortedWith(
            compareByDescending<ModuleAbsenceGroup> {
                when (it.standing) {
                    AbsenceStanding.EXCLUDED -> 3
                    AbsenceStanding.WARNING -> 2
                    AbsenceStanding.NORMAL -> 1
                }
            }.thenByDescending { it.unjustifiedCount }
                .thenByDescending { it.totalCount }
        )
}

private fun formatSessionType(raw: String, lang: AppLanguage): String {
    val norm = raw.trim().lowercase(Locale.ROOT)
    return when {
        norm == "cm" || norm.contains("cours") || norm.contains("محاضر") || norm.contains("lecture") -> when (lang) {
            AppLanguage.ARABIC -> "محاضرة"
            AppLanguage.FRENCH -> "Cours"
            AppLanguage.ENGLISH -> "Lecture"
        }
        norm == "td" || norm.contains("dirig") || norm.contains("موجه") -> "TD"
        norm == "tp" || norm.contains("prat") || norm.contains("تطبيق") -> "TP"
        else -> BidiText.auto(raw.trim())
    }
}

private fun formatSyncTimestamp(iso: String?): String? {
    if (iso.isNullOrBlank()) return null
    return iso.replace("T", " ").substringBefore(".").take(16)
}
