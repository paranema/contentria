# 0010. 1Gi 컨테이너 환경의 JVM 힙 상한(MaxRAMPercentage) 50% 설정

- **상태**: Accepted
- **관련 컨텍스트**: `공통 (api · worker · batch)`

## 맥락

`contentria-backend-api`, `contentria-backend-worker`, `contentria-backend-batch` 컨테이너는 Kubernetes `limits.memory: 1Gi`(1,024 MiB)로 운영 중이다. 별도 힙 옵션을 지정하지 않으면 JVM 기본값인 `MaxRAMPercentage=25.0`이 적용되어 실제 최대 힙(`MaxHeapSize`)이 256 MiB로 제한된다.

평상시 Spring Boot, Hibernate, Kafka 클라이언트, OpenTelemetry, Pyroscope Java Agent가 상주하는 것만으로 힙의 약 120~150 MiB를 사용한다. 이 때문에 순간 작업에 쓸 수 있는 여유 힙이 약 100 MiB에 불과했고, 86개 테크 기업 채용 공고 병렬 수집 중 일시적 파싱 부하가 겹쳤을 때 컨테이너 전체 메모리에는 여유가 남아 있는데도 `java.lang.OutOfMemoryError: Java heap space`가 발생했다.

## 검토한 대안

| 대안 | 장점 | 단점 | 채택 여부 |
| :--- | :--- | :--- | :--- |
| 기본값 유지 (`MaxRAMPercentage=25%`, 256 MiB) | 커널 OOMKilled 위험이 가장 낮음 | 1Gi 컨테이너에서 300~400 MiB가 유휴 상태로 남는데도 힙 부족 OOM 발생 | 미채택 |
| **컨테이너 1Gi 유지 + `MaxRAMPercentage=50%` (512 MiB)** | **추가 자원 증설 없이 힙 2배 확보, Non-Heap 여유 약 512 MiB 유지** | **트래픽이나 상주 힙이 크게 늘면 추후 컨테이너 증설 필요** | **채택** |
| 컨테이너 1Gi 유지 + `MaxRAMPercentage=75%` (768 MiB) | 힙 공간을 최대한 넓게 확보 | Non-Heap(Metaspace·스레드 스택·CodeCache·Direct Buffer·Pyroscope, 고정 약 250~400 MiB)과 합산 시 1Gi를 초과해 커널 OOMKilled(exit code 137) 위험 | 미채택 |
| 즉시 컨테이너 `limits.memory`를 2Gi로 증설 | 모든 영역에 여유 확보 | 현재 1Gi 내부 메모리도 절반 가까이 미사용 상태라 과할당 | 미채택 |

## 결정

1. `contentria-backend-api`, `contentria-backend-worker`, `contentria-backend-batch`의 `JAVA_TOOL_OPTIONS`에 `-XX:MaxRAMPercentage=50.0`을 명시한다.
   - `1Gi` 컨테이너 기준 최대 힙은 512 MiB로 설정되고, 나머지 약 512 MiB는 Metaspace, 스레드 스택, CodeCache, Direct Buffer, Java Agent(Pyroscope) 등 Non-Heap 영역으로 확보한다.
2. 대용량 외부 응답 파싱처럼 힙을 불필요하게 점유하는 로직(예: Greenhouse 목록 조회의 `?content=true`, DART `corpCode.xml` DOM 파싱)은 힙 증설로 덮지 않고 스트리밍·경량 조회로 함께 개선한다.
3. 향후 `50%` 설정에서도 힙 부족이 반복되거나 컨테이너 전체 메모리 사용량(Working Set)이 상시 800~850 MiB를 넘기기 시작하면, 컨테이너 `limits.memory`를 `2Gi`로 증설하고 `MaxRAMPercentage`를 `65~70%`로 재조정한다.

## 결과

- **긍정적 결과**: 컨테이너 메모리 상한을 늘리지 않고도 `api`, `worker`, `batch`의 사용 가능 힙이 256 MiB에서 512 MiB로 두 배 늘어나 일시적 배치·트래픽 스파이크에 대한 내성이 높아졌다.
- **감수하는 한계**: 1Gi 컨테이너에서 Non-Heap 사용량이 500 MiB를 넘는 워크로드가 추가되면 커널 OOMKilled가 발생할 수 있으므로, Grafana에서 파드별 `container_memory_working_set_bytes` 추이를 함께 관찰해야 한다.
