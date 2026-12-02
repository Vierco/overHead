package com.alvarez.overhead.data.repository

import com.alvarez.overhead.core.Result
import com.alvarez.overhead.core.TestDispatcherProvider
import com.alvarez.overhead.data.Fixtures
import com.alvarez.overhead.data.remote.RouteService
import com.alvarez.overhead.data.remote.dto.RouteDto
import com.alvarez.overhead.domain.error.DataError
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.TestTimeSource

class RouteRepositoryImplTest {
    private val service = mockk<RouteService>()
    private val dispatcher = StandardTestDispatcher()
    private val repository = RouteRepositoryImpl(
        service = service,
        dispatchers = TestDispatcherProvider(dispatcher),
        timeSource = TestTimeSource(),
    )

    @Test
    fun `given a known route when requested twice then the second comes from cache`() = runTest(dispatcher) {
        // Given
        coEvery { service.route("AZ", "AZU8755") } returns Fixtures.decode<RouteDto>("routes/azu8755.json")

        // When
        repository.getRoute("AZU8755")
        val second = repository.getRoute("AZU8755")

        // Then
        assertEquals("VCP", (second as Result.Success).value?.destination?.iata)
        coVerify(exactly = 1) { service.route("AZ", "AZU8755") }
    }

    @Test
    fun `given a 404 when requested then there is no route and the absence is cached`() = runTest(dispatcher) {
        // Given
        coEvery { service.route(any(), any()) } throws httpError(404)

        // When
        val first = repository.getRoute("XXX0")
        val second = repository.getRoute("XXX0")

        // Then
        assertEquals(Result.Success(null), first)
        assertEquals(Result.Success(null), second)
        coVerify(exactly = 1) { service.route(any(), any()) }
    }

    @Test
    fun `given a server error when requested then it fails and is not cached`() = runTest(dispatcher) {
        // Given
        coEvery { service.route(any(), any()) } throws httpError(503)

        // When
        val first = repository.getRoute("IBE621")
        repository.getRoute("IBE621")

        // Then
        assertEquals(Result.Failure(DataError.Server(503)), first)
        coVerify(exactly = 2) { service.route("IB", "IBE621") }
    }

    private fun httpError(code: Int): HttpException =
        HttpException(Response.error<Unit>(code, "".toResponseBody("text/plain".toMediaType())))
}
