package com.junkfood.seal.ui.page.downloadv2.configure

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.junkfood.seal.App.Companion.context
import com.junkfood.seal.R
import com.junkfood.seal.database.objects.CommandTemplate
import com.junkfood.seal.download.DownloaderV2
import com.junkfood.seal.download.Task
import com.junkfood.seal.util.DownloadUtil
import com.junkfood.seal.util.ImageDownloadUtil
import com.junkfood.seal.util.ImageSniffer
import com.junkfood.seal.util.PlaylistResult
import com.junkfood.seal.util.ToastUtil
import com.junkfood.seal.util.VideoInfo
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "DownloadDialogViewModel"

class DownloadDialogViewModel(private val downloader: DownloaderV2) : ViewModel() {

    sealed interface SelectionState {
        data object Idle : SelectionState

        data class PlaylistSelection(val result: PlaylistResult) : SelectionState

        data class FormatSelection(val info: VideoInfo) : SelectionState
    }

    sealed interface SheetState {
        data object InputUrl : SheetState

        data class Configure(val urlList: List<String>) : SheetState

        data class Loading(val taskKey: String, val job: Job) : SheetState

        data class Error(val action: Action, val throwable: Throwable) : SheetState
    }

    sealed interface SheetValue {
        data object Expanded : SheetValue

        data object Hidden : SheetValue
    }

    sealed interface Action {
        data object HideSheet : Action

        data class ShowSheet(val urlList: List<String>? = null) : Action

        data class ProceedWithURLs(val urlList: List<String>) : Action

        data object Reset : Action

        data class FetchPlaylist(
            val url: String,
            val preferences: DownloadUtil.DownloadPreferences,
        ) : Action

        data class FetchFormats(
            val url: String,
            val audioOnly: Boolean,
            val preferences: DownloadUtil.DownloadPreferences,
        ) : Action

        data class DownloadWithPreset(
            val urlList: List<String>,
            val preferences: DownloadUtil.DownloadPreferences,
        ) : Action

        data class RunCommand(
            val url: String,
            val template: CommandTemplate,
            val preferences: DownloadUtil.DownloadPreferences,
        ) : Action

        data class SniffImages(val url: String) : Action

        data object Cancel : Action
    }

    private val mSelectionStateFlow: MutableStateFlow<SelectionState> =
        MutableStateFlow(SelectionState.Idle)
    private val mSheetStateFlow: MutableStateFlow<SheetState> =
        MutableStateFlow(SheetState.InputUrl)
    private val mSheetValueFlow: MutableStateFlow<SheetValue> = MutableStateFlow(SheetValue.Hidden)

    val selectionStateFlow = mSelectionStateFlow.asStateFlow()
    val sheetStateFlow = mSheetStateFlow.asStateFlow()
    val sheetValueFlow = mSheetValueFlow.asStateFlow()

    private val sheetState
        get() = sheetStateFlow.value

    fun postAction(action: Action) {
        with(action) {
            when (this) {
                is Action.ProceedWithURLs -> proceedWithUrls(this)
                is Action.FetchFormats -> fetchFormat(this)
                is Action.FetchPlaylist -> fetchPlaylist(this)
                is Action.DownloadWithPreset -> downloadWithPreset(urlList, preferences)
                is Action.RunCommand -> runCommand(url, template, preferences)
                is Action.SniffImages -> sniffImagesFromUrl(url)
                Action.HideSheet -> hideDialog()
                is Action.ShowSheet -> showDialog(this)
                Action.Cancel -> cancel()
                Action.Reset -> resetSelectionState()
            }
        }
    }

    private fun sniffImagesFromUrl(url: String) {
        val taskKey = "SniffImages_$url"
        val job =
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    ToastUtil.makeToastSuspend(context.getString(R.string.sniffing_images))
                    val images = ImageSniffer.sniffImagesSuspend(context, url)
                    if (!isActive) return@launch
                    if (images.isNotEmpty()) {
                        ToastUtil.makeToastSuspend(
                            context.getString(R.string.sniff_images_found, images.size)
                        )
                        ImageDownloadUtil.downloadImages(
                            appContext = context,
                            imageUrls = images,
                            pageUrl = url,
                        )
                    } else {
                        ToastUtil.makeToastSuspend(
                            context.getString(R.string.sniff_images_not_found)
                        )
                    }
                    withContext(Dispatchers.Main) {
                        if (isActive && (sheetState as? SheetState.Loading)?.taskKey == taskKey) {
                            hideDialog(cancelLoading = false)
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (th: Throwable) {
                    th.printStackTrace()
                    ToastUtil.makeToastSuspend(context.getString(R.string.sniff_images_not_found))
                    withContext(Dispatchers.Main) {
                        if (isActive && (sheetState as? SheetState.Loading)?.taskKey == taskKey) {
                            hideDialog(cancelLoading = false)
                        }
                    }
                }
            }
        mSheetStateFlow.update { SheetState.Loading(taskKey = taskKey, job = job) }
    }

    private fun proceedWithUrls(action: Action.ProceedWithURLs) {
        mSheetStateFlow.update { SheetState.Configure(action.urlList) }
    }

    private fun fetchPlaylist(action: Action.FetchPlaylist) {
        val (url, preferences) = action
        val taskKey = "FetchPlaylist_$url"

        val job =
            viewModelScope.launch(Dispatchers.IO) {
                DownloadUtil.getPlaylistOrVideoInfo(
                        playlistURL = url,
                        downloadPreferences = preferences,
                    )
                    .onSuccess { info ->
                        withContext(Dispatchers.Main) {
                            if (!isActive || (sheetState as? SheetState.Loading)?.taskKey != taskKey) {
                                return@withContext
                            }
                            when (info) {
                                is PlaylistResult -> {
                                    mSelectionStateFlow.update {
                                        SelectionState.PlaylistSelection(result = info)
                                    }
                                    hideDialog(cancelLoading = false)
                                }

                                is VideoInfo -> {
                                    if (info.formats.isNullOrEmpty()) {
                                        mSheetStateFlow.update {
                                            SheetState.Error(
                                                action = action,
                                                throwable =
                                                    IllegalStateException(
                                                        "No downloadable formats found"
                                                    ),
                                            )
                                        }
                                    } else {
                                        mSelectionStateFlow.update {
                                            SelectionState.FormatSelection(info = info)
                                        }
                                        hideDialog(cancelLoading = false)
                                    }
                                }
                            }
                        }
                    }
                    .onFailure { th ->
                        if (th is CancellationException) throw th
                        withContext(Dispatchers.Main) {
                            if (!isActive || (sheetState as? SheetState.Loading)?.taskKey != taskKey) {
                                return@withContext
                            }
                            mSheetStateFlow.update {
                                SheetState.Error(action = action, throwable = th)
                            }
                        }
                    }
            }
        mSheetStateFlow.update { SheetState.Loading(taskKey = taskKey, job = job) }
    }

    private fun fetchFormat(action: Action.FetchFormats) {
        val (url, audioOnly, preferences) = action
        val taskKey = "FetchFormat_$url"

        val job =
            viewModelScope.launch(Dispatchers.IO) {
                DownloadUtil.fetchVideoInfoFromUrl(
                        url = url,
                        preferences = preferences.copy(extractAudio = audioOnly),
                        taskKey = taskKey,
                    )
                    .onSuccess { info ->
                        withContext(Dispatchers.Main) {
                            if (!isActive || (sheetState as? SheetState.Loading)?.taskKey != taskKey) {
                                return@withContext
                            }
                            if (info.formats.isNullOrEmpty()) {
                                mSheetStateFlow.update {
                                    SheetState.Error(
                                        action = action,
                                        throwable =
                                            IllegalStateException("No downloadable formats found"),
                                    )
                                }
                            } else {
                                mSelectionStateFlow.update {
                                    SelectionState.FormatSelection(info = info)
                                }
                                hideDialog(cancelLoading = false)
                            }
                        }
                    }
                    .onFailure { th ->
                        if (th is CancellationException) throw th
                        withContext(Dispatchers.Main) {
                            if (!isActive || (sheetState as? SheetState.Loading)?.taskKey != taskKey) {
                                return@withContext
                            }
                            mSheetStateFlow.update { SheetState.Error(action, throwable = th) }
                        }
                    }
            }

        mSheetStateFlow.update { SheetState.Loading(taskKey = taskKey, job = job) }
    }

    private fun downloadWithPreset(
        urlList: List<String>,
        preferences: DownloadUtil.DownloadPreferences,
    ) {
        urlList.forEach { downloader.enqueue(Task(url = it, preferences = preferences)) }
        hideDialog()
    }

    private fun runCommand(
        url: String,
        template: CommandTemplate,
        preferences: DownloadUtil.DownloadPreferences,
    ) {
        val task =
            Task(
                url = url,
                type = Task.TypeInfo.CustomCommand(template = template),
                preferences = preferences,
            )
        downloader.enqueue(task)
        hideDialog()
    }

    private fun hideDialog(cancelLoading: Boolean = true) {
        if (cancelLoading && sheetState is SheetState.Loading) {
            cancel()
        }
        mSheetValueFlow.update { SheetValue.Hidden }
        mSheetStateFlow.update { SheetState.InputUrl }
    }

    private fun showDialog(action: Action.ShowSheet) {
        val urlList = action.urlList
        if (!urlList.isNullOrEmpty()) {
            mSheetStateFlow.update { SheetState.Configure(urlList) }
        } else {
            mSheetStateFlow.update { SheetState.InputUrl }
        }
        mSheetValueFlow.update { SheetValue.Expanded }
    }

    private fun cancel(): Boolean {
        return when (val state = sheetState) {
            is SheetState.Loading -> {
                val res = YoutubeDL.destroyProcessById(id = state.taskKey)
                state.job.cancel()
                res
            }
            else -> false
        }
    }

    private fun resetSelectionState() {
        mSelectionStateFlow.update { SelectionState.Idle }
    }
}
