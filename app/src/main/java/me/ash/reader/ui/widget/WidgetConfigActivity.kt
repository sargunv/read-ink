package me.ash.reader.ui.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.lifecycleScope
import androidx.work.WorkManager
import dagger.hilt.android.AndroidEntryPoint
import dev.sargunv.ink.Button
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.Page
import dev.sargunv.ink.Rule
import dev.sargunv.ink.SectionHeading
import dev.sargunv.ink.SectionHeadingDefaults
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import dev.sargunv.ink.Text
import dev.sargunv.ink.TopBar
import javax.inject.Inject
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.LocalDarkTheme
import me.ash.reader.infrastructure.preference.SettingsProvider
import me.ash.reader.ui.component.base.einkScrollCleanup
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.theme.AppTheme

@AndroidEntryPoint
class WidgetConfigActivity : ComponentActivity() {

    @Inject lateinit var repository: WidgetRepository
    @Inject lateinit var settingsProvider: SettingsProvider
    @Inject lateinit var workManager: WorkManager
    private val glanceManager by lazy { GlanceAppWidgetManager(this) }
    private val appWidgetManager by lazy { AppWidgetManager.getInstance(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val glanceId = glanceManager.getGlanceIdBy(intent)

        if (glanceId == null) {
            finish()
            return
        }

        val appWidgetId = glanceManager.getAppWidgetId(glanceId)

        val cardIds = runBlocking { glanceManager.getGlanceIds(ArticleCardWidget::class.java) }

        val isCard = cardIds.contains(glanceId)

        val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        setResult(Activity.RESULT_CANCELED, resultValue)

        enableEdgeToEdge()

        val config = runBlocking { repository.getConfig(appWidgetId) }

        setContent {
            settingsProvider.ProvidesSettings {
                AppTheme(useDarkTheme = LocalDarkTheme.current.isDarkTheme()) {
                    var config: WidgetConfig by remember { mutableStateOf(config) }

                    val dataSources =
                        repository.getCurrentDataSources().collectAsStateValue(emptyList())
                    val listState = rememberLazyListState()

                    // Paper has no floating action button: the page's one committing action is a
                    // primary button at its foot, under a rule.
                    Page(
                        topBar = { TopBar(title = stringResource(R.string.widget_settings)) },
                        bottomBar = {
                            DoneBar(onClick = { updateWidget(config, glanceId, appWidgetId, isCard) })
                        },
                    ) { padding ->
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().einkScrollCleanup(listState),
                            state = listState,
                            contentPadding = padding,
                        ) {
                            if (!isCard) {
                                item {
                                    SectionHeading(
                                        text = stringResource(R.string.theme),
                                        contentPadding = SectionHeadingDefaults.FirstContentPadding,
                                    )
                                }
                                item {
                                    ThemePicker(
                                        modifier = Modifier.fillMaxWidth(),
                                        selected = config.theme,
                                    ) {
                                        config = config.copy(theme = it)
                                    }
                                }
                            }
                            item {
                                SectionHeading(
                                    text = stringResource(R.string.data_source),
                                    contentPadding =
                                        if (isCard) {
                                            SectionHeadingDefaults.FirstContentPadding
                                        } else {
                                            SectionHeadingDefaults.ContentPadding
                                        },
                                )
                            }

                            items(dataSources) { (name, dataSource) ->
                                SingleChoiceItem(
                                    selected = config.dataSource == dataSource,
                                    onClick = { config = config.copy(dataSource = dataSource) },
                                    title = name,
                                    description =
                                        when (dataSource) {
                                            is DataSource.Account ->
                                                stringResource(R.string.account)
                                            is DataSource.Feed -> stringResource(R.string.feed)
                                            is DataSource.Group ->
                                                stringResource(R.string.folder)
                                        },
                                )
                            }
                            item { Spacer(modifier = Modifier.height(24.dp)) }
                        }
                    }
                }
            }
        }
    }

    fun updateWidget(
        config: WidgetConfig,
        glanceId: GlanceId,
        appWidgetId: Int,
        isCard: Boolean,
    ) {
        lifecycleScope
            .launch {
                repository.writeConfig(appWidgetId, config)
                if (isCard) {
                    ArticleCardWidget().update(this@WidgetConfigActivity, id = glanceId)
                } else {
                    ArticleListWidget().update(this@WidgetConfigActivity, id = glanceId)
                }
            }
            .invokeOnCompletion {
                val resultValue =
                    Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                setResult(RESULT_OK, resultValue)
                finish()
            }
    }
}

/** The foot of the page: a rule, then the primary "Done" button at the end of the gutter. */
@Composable
private fun DoneBar(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth().background(InkTheme.colors.paper)) {
        Rule()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            Button(onClick = onClick) { Text(stringResource(R.string.done)) }
        }
    }
}

/**
 * The widget's typeface, as a list of two options with a check on the chosen one; each name is set
 * in the typeface it names.
 */
@Composable
fun ThemePicker(modifier: Modifier = Modifier, selected: Theme?, onClick: (Theme) -> Unit) {
    Column(modifier = modifier) {
        ThemeButton(
            text = "Sans Serif",
            fontFamily = FontFamily.SansSerif,
            fontWeight = null,
            selected = selected == Theme.SansSerif,
            onClick = { onClick(Theme.SansSerif) },
        )
        ThemeButton(
            text = "Serif",
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            selected = selected == Theme.Serif,
            onClick = { onClick(Theme.Serif) },
        )
    }
}

/** An option of [ThemePicker] whose name previews [fontFamily]. */
@Composable
private fun ThemeButton(
    text: String,
    fontFamily: FontFamily,
    fontWeight: FontWeight?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Each label previews its own font.
    SettingsRow(
        title = text,
        onClick = onClick,
        modifier = modifier,
        end = SettingsRowEnd.Check(selected),
        titleStyle =
            InkTheme.type.rowTitle.merge(fontFamily = fontFamily, fontWeight = fontWeight),
        showHairline = false,
    )
}

/** A data source the widget can show, with a check when it is the chosen one. */
@Composable
fun SingleChoiceItem(
    selected: Boolean,
    onClick: () -> Unit,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    SettingsRow(
        title = title,
        onClick = onClick,
        modifier = modifier,
        description = description,
        end = SettingsRowEnd.Check(selected),
        showHairline = false,
    )
}

@Preview
@Composable
private fun Preview() {
    Column(modifier = Modifier.background(InkTheme.colors.paper)) {
        var selected by remember { mutableStateOf(Theme.SansSerif) }
        SectionHeading("Theme")
        ThemePicker(
            modifier = Modifier.fillMaxWidth(),
            selected = selected,
            onClick = { selected = it },
        )
        SectionHeading("Data source")
        SingleChoiceItem(
            selected = false,
            title = "Read Ink",
            description = "Account",
            onClick = {},
        )
        SingleChoiceItem(
            selected = true,
            title = "Android",
            description = "Group",
            onClick = {},
        )
    }
}
