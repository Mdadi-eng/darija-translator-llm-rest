<?php
// PHP client for the Darija Translator REST service (HTTP Basic auth via cURL).
// Run:  php -S localhost:8000   then open http://localhost:8000
$config = [
    'url'  => getenv('TRANSLATOR_URL') ?: 'http://localhost:8080/api',
    'user' => getenv('API_USER') ?: 'admin',
    'pass' => getenv('API_PASSWORD') ?: 'admin123',
];

function translate(array $cfg, string $text, string $source, string $script): array
{
    $ch = curl_init(rtrim($cfg['url'], '/') . '/translate');
    curl_setopt_array($ch, [
        CURLOPT_POST           => true,
        CURLOPT_RETURNTRANSFER => true,
        CURLOPT_TIMEOUT        => 40,
        CURLOPT_HTTPAUTH       => CURLAUTH_BASIC,
        CURLOPT_USERPWD        => $cfg['user'] . ':' . $cfg['pass'],
        CURLOPT_HTTPHEADER     => ['Content-Type: application/json', 'Accept: application/json'],
        CURLOPT_POSTFIELDS     => json_encode(
            ['text' => $text, 'sourceLanguage' => $source, 'script' => $script],
            JSON_UNESCAPED_UNICODE
        ),
    ]);
    $body = curl_exec($ch);
    $code = curl_getinfo($ch, CURLINFO_HTTP_CODE);
    $err  = curl_error($ch);
    curl_close($ch);

    if ($body === false) {
        return ['ok' => false, 'message' => "Cannot reach the server: $err"];
    }
    $data = json_decode($body, true) ?: [];
    if ($code === 401) {
        return ['ok' => false, 'message' => 'Authentication failed (HTTP 401)'];
    }
    if ($code >= 400) {
        return ['ok' => false, 'message' => $data['error'] ?? "HTTP $code"];
    }
    return ['ok' => true, 'message' => $data['translation'] ?? ''];
}

$text = trim($_POST['text'] ?? '');
$source = $_POST['source'] ?? 'auto';
$script = ($_POST['script'] ?? 'arabic') === 'latin' ? 'latin' : 'arabic';
$result = null;
if ($_SERVER['REQUEST_METHOD'] === 'POST' && $text !== '') {
    $result = translate($config, $text, $source, $script);
}
$h = fn($s) => htmlspecialchars((string)$s, ENT_QUOTES, 'UTF-8');
?>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<title>Darija Translator - PHP client</title>
<style>
 body{font-family:system-ui,sans-serif;max-width:640px;margin:40px auto;padding:0 16px}
 textarea{width:100%;box-sizing:border-box;padding:8px;font:inherit}
 button{padding:8px 16px;background:#c1272d;color:#fff;border:0;border-radius:6px;cursor:pointer}
 .out{margin-top:20px;padding:14px;border:1px solid #ccc;border-radius:8px;font-size:1.3em;white-space:pre-wrap}
 .err{color:#c1272d;border-color:#c1272d}
</style>
</head>
<body>
<h1>🇲🇦 Darija Translator <small>(PHP client)</small></h1>
<form method="post">
  <textarea name="text" rows="5" placeholder="Enter text to translate…"><?= $h($text) ?></textarea>
  <p>
    <select name="source">
      <?php foreach (['auto' => 'Auto-detect', 'English' => 'English', 'French' => 'French', 'Spanish' => 'Spanish'] as $v => $l): ?>
        <option value="<?= $h($v) ?>" <?= $source === $v ? 'selected' : '' ?>><?= $h($l) ?></option>
      <?php endforeach; ?>
    </select>
    <select name="script">
      <option value="arabic" <?= $script === 'arabic' ? 'selected' : '' ?>>Arabic script</option>
      <option value="latin" <?= $script === 'latin' ? 'selected' : '' ?>>Latin (Arabizi)</option>
    </select>
    <button type="submit">Translate</button>
  </p>
</form>
<?php if ($result): ?>
  <div class="out <?= $result['ok'] ? '' : 'err' ?>" dir="auto"><?= $h($result['message']) ?></div>
<?php endif; ?>
</body>
</html>
