# Тихе небо 4.9 (versionCode 42)

## Виправлено
- Виправлено `SocketTimeoutException` при зверненні до Gemini: першою пробується найшвидша модель `gemini-2.5-flash-lite`, додано `maxOutputTokens: 512`, збільшено таймаут з'єднання до 10 с і читання до 20 с.
