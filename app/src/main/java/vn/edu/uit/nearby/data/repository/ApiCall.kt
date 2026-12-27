package vn.edu.uit.nearby.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import retrofit2.Response
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.data.mapper.ErrorMapper

/** Runs one API call and maps any failure once, without swallowing cancellation. */
internal suspend fun <T> apiCall(
    dispatcher: CoroutineDispatcher,
    errorMapper: ErrorMapper,
    block: suspend () -> T
): AppResult<T> = withContext(dispatcher) {
    try {
        AppResult.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (t: Throwable) {
        AppResult.Error(errorMapper.map(t))
    }
}

/** Retrofit does not throw for a failed call that returns [Response]. */
internal fun Response<Unit>.requireSuccess() {
    if (!isSuccessful) throw HttpException(this)
}
