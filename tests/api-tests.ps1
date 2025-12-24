# Комплексные Интеграционные Тесты API
# Полный набор тестов: happy paths, edge cases, валидация, идемпотентность

# для винды

$API_BASE = "http://localhost:8080/api/v1"
$TEST_USER_ID = Get-Random -Minimum 10000 -Maximum 99999

$ПройденоТестов = 0
$ПровалилосьТестов = 0

function Тест {
    param(
        [string]$Название,
        [scriptblock]$Тело
    )
    
    Write-Host "`n=== $Название ===" -ForegroundColor Cyan
    try {
        & $Тело
        Write-Host "✅ УСПЕХ" -ForegroundColor Green
        $script:ПройденоТестов++
    } catch {
        Write-Host "❌ ПРОВАЛ: $_" -ForegroundColor Red
        $script:ПровалилосьТестов++
    }
}

function Проверить {
    param($Факт, $Ожидание, $Сообщение = "Значения должны совпадать")
    if ($Факт -ne $Ожидание) {
        throw "$Сообщение. Ожидание: $Ожидание, Факт: $Факт"
    }
}

function Проверить-Условие {
    param($Условие, $Сообщение)
    if (-not $Условие) {
        throw $Сообщение
    }
}

function Ожидать-Статус {
    param([string]$OrderId, [string]$Статус, [int]$Попыток = 10)
    
    Write-Host "  Ожидаем статус '$Статус' (макс ${Попыток}с)..." -NoNewline
    
    for ($i = 0; $i -lt $Попыток; $i++) {
        try {
            $order = Invoke-RestMethod -Uri "$API_BASE/orders/$OrderId"
            if ($order.status -eq $Статус) {
                Write-Host " ✓ (${i}с)"
                return $order
            }
            Write-Host "." -NoNewline
            Start-Sleep -Seconds 1
        } catch {
            Write-Host "." -NoNewline
            Start-Sleep -Seconds 1
        }
    }
    
    throw "Заказ не достиг статуса '$Статус' за ${Попыток} секунд"
}

Write-Host "🚀 Комплексное Тестирование API" -ForegroundColor Yellow
Write-Host "Пользователь: $TEST_USER_ID (случайный для изоляции)`n"

# ==================== HAPPY PATH ====================

Тест "1. Создание счёта и получение нулевого баланса" {
    $result = Invoke-RestMethod -Uri "$API_BASE/payments/balance?userId=$TEST_USER_ID"
    Проверить $result.userId $TEST_USER_ID
    Проверить $result.balance 0 "Новый счёт должен иметь баланс 0"
}

Тест "2. Пополнение баланса" {
    $result = Invoke-RestMethod -Method POST -Uri "$API_BASE/payments/topup?userId=$TEST_USER_ID&amount=10000"
    Проверить $result.balance 10000
}

Тест "3. Проверка сохранения баланса" {
    $result = Invoke-RestMethod -Uri "$API_BASE/payments/balance?userId=$TEST_USER_ID"
    Проверить $result.balance 10000
}

Тест "4. Создание заказа (достаточно средств)" {
    $body = @{ userId = $TEST_USER_ID; amount = 500 } | ConvertTo-Json
    $result = Invoke-RestMethod -Method POST -Uri "$API_BASE/orders" `
        -Headers @{"Content-Type"="application/json"} -Body $body
    
    Проверить-Условие ($null -ne $result.id) "ID заказа должен быть назначен"
    Проверить $result.status "NEW"
    Проверить $result.amount 500
    
    $script:TestOrderId = $result.id
}

Тест "5. Асинхронная обработка заказа (NEW → FINISHED)" {
    $order = Ожидать-Статус -OrderId $script:TestOrderId -Статус "FINISHED"
    Проверить $order.status "FINISHED"
}

Тест "6. Списание средств после оплаты" {
    $result = Invoke-RestMethod -Uri "$API_BASE/payments/balance?userId=$TEST_USER_ID"
    Проверить $result.balance 9500
}

Тест "7. Получение списка заказов" {
    $result = Invoke-RestMethod -Uri "$API_BASE/orders?userId=$TEST_USER_ID"
    Проверить-Условие ($result.Count -ge 1) "Должен быть минимум 1 заказ"
}

# ==================== ВАЛИДАЦИЯ (ИСПРАВЛЕННЫЕ БАГИ) ====================

Тест "8. Отрицательное пополнение отклоняется" {
    try {
        Invoke-RestMethod -Method POST -Uri "$API_BASE/payments/topup?userId=$TEST_USER_ID&amount=-1000"
        throw "Должна быть ошибка!"
    } catch {
        Проверить-Условие ($_.Exception.Message -like "*400*") "Должен вернуть 400"
    }
}

Тест "9. Нулевое пополнение отклоняется" {
    try {
        Invoke-RestMethod -Method POST -Uri "$API_BASE/payments/topup?userId=$TEST_USER_ID&amount=0"
        throw "Должна быть ошибка!"
    } catch {
        Проверить-Условие ($_.Exception.Message -like "*400*") "Должен вернуть 400"
    }
}

Тест "10. Огромная сумма отклоняется (лимит 1млн)" {
    try {
        Invoke-RestMethod -Method POST -Uri "$API_BASE/payments/topup?userId=$TEST_USER_ID&amount=99999999"
        throw "Должна быть ошибка!"
    } catch {
        Проверить-Условие ($_.Exception.Message -like "*400*") "Должен отклонить > 1000000"
    }
}

Тест "11. Отрицательный userId отклоняется" {
    try {
        Invoke-RestMethod -Method POST -Uri "$API_BASE/payments/topup?userId=-1&amount=100"
        throw "Должна быть ошибка!"
    } catch {
        Проверить-Условие ($_.Exception.Message -like "*400*") "Должен отклонить userId < 0"
    }
}

Тест "12. Отрицательный заказ отклоняется" {
    try {
        $body = @{ userId = $TEST_USER_ID; amount = -100 } | ConvertTo-Json
        Invoke-RestMethod -Method POST -Uri "$API_BASE/orders" `
            -Headers @{"Content-Type"="application/json"} -Body $body
        throw "Должна быть ошибка!"
    } catch {
        Проверить-Условие ($_.Exception.Message -like "*400*") "Должен отклонить отрицательный заказ"
    }
}

Тест "13. Нулевой заказ отклоняется" {
    try {
        $body = @{ userId = $TEST_USER_ID; amount = 0 } | ConvertTo-Json
        Invoke-RestMethod -Method POST -Uri "$API_BASE/orders" `
            -Headers @{"Content-Type"="application/json"} -Body $body
        throw "Должна быть ошибка!"
    } catch {
        Проверить-Условие ($_.Exception.Message -like "*400*") "Должен отклонить нулевой заказ"
    }
}

# ==================== EDGE CASES ====================

Тест "14. Заказ превышающий баланс (отмена)" {
    $body = @{ userId = $TEST_USER_ID; amount = 50000 } | ConvertTo-Json
    $result = Invoke-RestMethod -Method POST -Uri "$API_BASE/orders" `
        -Headers @{"Content-Type"="application/json"} -Body $body
    
    $order = Ожидать-Статус -OrderId $result.id -Статус "CANCELLED"
    Проверить $order.status "CANCELLED"
}

Тест "15. Баланс не изменился после отмены" {
    $result = Invoke-RestMethod -Uri "$API_BASE/payments/balance?userId=$TEST_USER_ID"
    Проверить $result.balance 9500
}

Тест "16. Несуществующий заказ возвращает 404 (не 500)" {
    try {
        $fakeId = "00000000-0000-0000-0000-000000000000"
        Invoke-RestMethod -Uri "$API_BASE/orders/$fakeId"
        throw "Должна быть ошибка!"
    } catch {
        Проверить-Условие ($_.Exception.Message -like "*404*") "Должен вернуть 404"
    }
}

Тест "17. @Valid отклоняет null userId" {
    try {
        $body = '{"userId":null,"amount":100}'
        Invoke-RestMethod -Method POST -Uri "$API_BASE/orders" `
            -Headers @{"Content-Type"="application/json"} -Body $body
        throw "Должна быть ошибка!"
    } catch {
        Проверить-Условие ($_.Exception.Message -like "*400*") "Должен отклонить null"
    }
}

# ==================== ИДЕМПОТЕНТНОСТЬ И CONCURRENCY ====================

Тест "18. Параллельные пополнения (проверка атомарности)" {
    $before = (Invoke-RestMethod -Uri "$API_BASE/payments/balance?userId=$TEST_USER_ID").balance
    
    $jobs = 1..3 | ForEach-Object {
        Start-Job -ScriptBlock {
            param($api, $userId)
            Invoke-RestMethod -Method POST -Uri "$api/payments/topup?userId=$userId&amount=100"
        } -ArgumentList $API_BASE, $TEST_USER_ID
    }
    
    $jobs | Wait-Job | Out-Null
    $jobs | Remove-Job
    
    $after = (Invoke-RestMethod -Uri "$API_BASE/payments/balance?userId=$TEST_USER_ID").balance
    Проверить $after ($before + 300) "Баланс должен увеличиться ровно на 300"
}

Тест "19. Сортировка заказов (новые первыми)" {
    $result = Invoke-RestMethod -Uri "$API_BASE/orders?userId=$TEST_USER_ID"
    Проверить-Условие ($result.Count -ge 2) "Нужно минимум 2 заказа"
    
    $first = [DateTime]::Parse($result[0].createdAt)
    $second = [DateTime]::Parse($result[1].createdAt)
    Проверить-Условие ($first -ge $second) "Должны быть отсортированы по убыванию"
}

Тест "20. Несколько последовательных заказов" {
    $orderIds = @()
    
    foreach ($amount in @(100, 200, 300)) {
        $body = @{ userId = $TEST_USER_ID; amount = $amount } | ConvertTo-Json
        $result = Invoke-RestMethod -Method POST -Uri "$API_BASE/orders" `
            -Headers @{"Content-Type"="application/json"} -Body $body
        $orderIds += $result.id
    }
    
    Write-Host "  Ожидаем обработку всех заказов..."
    foreach ($orderId in $orderIds) {
        $order = Ожидать-Статус -OrderId $orderId -Статус "FINISHED" -Попыток 10
    }
    
    $result = Invoke-RestMethod -Uri "$API_BASE/payments/balance?userId=$TEST_USER_ID"
    Проверить $result.balance 9200 "9800 - 100 - 200 - 300 = 9200"
}

Тест "21. Пустой список заказов для нового пользователя" {
    $newUserId = $TEST_USER_ID + 1000
    $result = Invoke-RestMethod -Uri "$API_BASE/orders?userId=$newUserId"
    Проверить $result.Count 0
}

# ==================== DTO И ТИПЫ ====================

Тест "22. Response использует DTO (не Map)" {
    $result = Invoke-RestMethod -Method POST -Uri "$API_BASE/payments/topup?userId=$TEST_USER_ID&amount=1000"
    Проверить-Условие ($null -ne $result.userId) "Должно быть поле userId"
    Проверить-Условие ($null -ne $result.balance) "Должно быть поле balance"
}

Тест "23. BigDecimal округляется до 2 знаков" {
    $result = Invoke-RestMethod -Method POST -Uri "$API_BASE/payments/topup?userId=$TEST_USER_ID&amount=100.12345"
    $balanceStr = $result.balance.ToString()
    $decimalPart = if ($balanceStr.Contains(".")) { $balanceStr.Split(".")[1] } else { "" }
    Проверить-Условие ($decimalPart.Length -le 2) "Должно быть макс 2 знака"
}

# ==================== ИТОГИ ====================

Write-Host "`n========================================" -ForegroundColor Yellow
Write-Host "РЕЗУЛЬТАТЫ ТЕСТИРОВАНИЯ" -ForegroundColor Yellow
Write-Host "========================================" -ForegroundColor Yellow
Write-Host "Пользователь: $TEST_USER_ID"
Write-Host "Всего тестов: $($ПройденоТестов + $ПровалилосьТестов)"
Write-Host "✅ Успешно: $ПройденоТестов" -ForegroundColor Green
Write-Host "❌ Провалено: $ПровалилосьТестов" -ForegroundColor Red

if ($ПровалилосьТестов -eq 0) {
    Write-Host "`n🎉 ВСЕ ТЕСТЫ ПРОЙДЕНЫ!" -ForegroundColor Green
    Write-Host "Система работает корректно. Можно запускать повторно без очистки БД." -ForegroundColor Green
    exit 0
} else {
    Write-Host "`n⚠️  Есть ошибки. Проверьте вывод выше." -ForegroundColor Red
    exit 1
}
