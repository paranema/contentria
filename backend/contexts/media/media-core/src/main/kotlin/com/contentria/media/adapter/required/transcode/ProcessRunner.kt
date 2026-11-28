package com.contentria.media.adapter.required.transcode

import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** `ffmpeg` 및 `ffprobe` 외부 프로세스를 실행하는 인터페이스이며, 테스트에서 대역으로 교체할 수 있도록 분리되어 있습니다. */
fun interface ProcessRunner {
    fun run(command: List<String>, timeout: Duration): ProcessResult
}

data class ProcessResult(val exitCode: Int, val stdout: String, val stderr: String) {
    val succeeded: Boolean get() = exitCode == 0
}

/** 워커 컨테이너 이미지에 설치된 로컬 바이너리를 실행하는 구현체입니다. */
class LocalProcessRunner : ProcessRunner {

    override fun run(command: List<String>, timeout: Duration): ProcessResult {
        val process = ProcessBuilder(command).start()
        // 파이프 버퍼가 가득 차 프로세스가 블로킹되지 않도록 실행 중 표준 출력과 에러 스트림을 비동기로 비웁니다.
        val stdout = CompletableFuture.supplyAsync({ process.inputStream.bufferedReader().readText() }, STREAMS)
        val stderr = CompletableFuture.supplyAsync({ process.errorStream.bufferedReader().readText() }, STREAMS)
        if (!process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
            process.destroyForcibly()
            return ProcessResult(-1, "", "timed out after $timeout")
        }
        return ProcessResult(process.exitValue(), stdout.join(), stderr.join())
    }

    private companion object {
        val STREAMS = Executors.newVirtualThreadPerTaskExecutor()
    }
}
