# Исправление сохранения состояния плеера

Сохранение очереди, текущего трека и позиции воспроизведения перестало работать из-за некорректного сравнения экземпляров плеера в `PlaybackService` после внедрения кроссфейда и обертки `ResumingForwardingPlayer`.

## Proposed Changes

### [Playback Service](file:///C:/PROG/Jasmine/app/src/main/java/com/nkds/hosikoouma/jasmine/PlaybackService.kt)

#### [MODIFY] [PlaybackService.kt](file:///C:/PROG/Jasmine/app/src/main/java/com/nkds/hosikoouma/jasmine/PlaybackService.kt)

1.  **Исправление сравнения плеера**: В методе `createPlayer` заменить сравнение `player == crossfadeManager.getCurrentPlayer()` на `forwardingPlayer == crossfadeManager.getCurrentPlayer()`. Внутренний `ExoPlayer` никогда не будет равен обертке `ForwardingPlayer`, из-за чего события сохранения никогда не срабатывали.
2.  **Гарантированное сохранение при закрытии**: В методе `onDestroy` вызвать `saveCurrentState(immediate = true)` перед отменой `serviceScope`. Это гарантирует, что текущая позиция будет записана в DataStore, даже если сервис убивается системой.
3.  **Логирование ошибок**: Добавить логирование в `restoreQueueToPlayer`, чтобы в будущем было легче отлаживать проблемы с восстановлением очереди из БД.

## Verification Plan

### Automated Tests
- Запуск приложения, добавление треков в очередь, изменение позиции.
- Перезапуск приложения (убийство процесса) и проверка восстановления очереди и позиции.

### Manual Verification
1. Запустить музыку.
2. Перемотать на середину трека.
3. Полностью закрыть приложение (через список запущенных).
4. Заново открыть приложение.
5. Убедиться, что плеер отображает тот же трек на той же секунде и очередь сохранена.
