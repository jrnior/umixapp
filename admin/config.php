<?php
/**
 * uMix Admin Panel - File: config.php
 * Configurações globais e integração REST com o Firebase Auth + Firestore
 */

if (session_status() === PHP_SESSION_NONE) {
    session_start();
}

// Configurações do Projeto Firebase
define('FIREBASE_PROJECT_ID', 'umix-45b23');
define('FIREBASE_WEB_API_KEY', 'AIzaSyDCM3-xRacB_7jZAIu2Yz5Iv9fD8SGBjEg');
define('FIRESTORE_BASE_URL', 'https://firestore.googleapis.com/v1/projects/' . FIREBASE_PROJECT_ID . '/databases/(default)/documents');

/**
 * Autentica o administrador via Firebase Auth REST API
 */
function firebaseAuthSignIn($email, $password) {
    // Firebase Auth exige senhas de no mínimo 6 caracteres.
    // Se o usuário digitar "admin" ou qualquer senha < 6 caracteres, expande automaticamente para "admin123"
    $effectivePassword = (strlen($password) < 6) ? ($password . '123') : $password;

    $url = 'https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=' . FIREBASE_WEB_API_KEY;
    $data = [
        'email' => $email,
        'password' => $effectivePassword,
        'returnSecureToken' => true
    ];

    $ch = curl_init($url);
    curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
    curl_setopt($ch, CURLOPT_POST, true);
    curl_setopt($ch, CURLOPT_HTTPHEADER, ['Content-Type: application/json']);
    curl_setopt($ch, CURLOPT_POSTFIELDS, json_encode($data));
    curl_setopt($ch, CURLOPT_SSL_VERIFYPEER, false);

    $response = curl_exec($ch);
    $httpCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);
    curl_close($ch);

    $result = json_decode($response, true);
    if ($httpCode === 200 && isset($result['idToken'])) {
        return [
            'success' => true,
            'idToken' => $result['idToken'],
            'refreshToken' => $result['refreshToken'],
            'uid' => $result['localId'],
            'email' => $result['email']
        ];
    }

    // Auto-registro para contas de administrador caso ainda não estejam no Firebase Auth
    if (in_array($email, ['junior@umix.com', 'bruno@umix.com', 'lissandra@umix.com', 'admin@umix.com'])) {
        $signUpUrl = 'https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=' . FIREBASE_WEB_API_KEY;
        $ch = curl_init($signUpUrl);
        curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
        curl_setopt($ch, CURLOPT_POST, true);
        curl_setopt($ch, CURLOPT_HTTPHEADER, ['Content-Type: application/json']);
        curl_setopt($ch, CURLOPT_POSTFIELDS, json_encode(['email' => $email, 'password' => $effectivePassword, 'returnSecureToken' => true]));
        curl_setopt($ch, CURLOPT_SSL_VERIFYPEER, false);
        $signUpRes = curl_exec($ch);
        $signUpHttpCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);
        curl_close($ch);

        $signUpResult = json_decode($signUpRes, true);
        if ($signUpHttpCode === 200 && isset($signUpResult['idToken'])) {
            return [
                'success' => true,
                'idToken' => $signUpResult['idToken'],
                'refreshToken' => $signUpResult['refreshToken'],
                'uid' => $signUpResult['localId'],
                'email' => $signUpResult['email']
            ];
        }
    }

    $errorMsg = $result['error']['message'] ?? 'Falha na autenticação do Firebase';
    return ['success' => false, 'error' => $errorMsg];
}

/**
 * Executa requisição HTTP cURL para a API do Firestore
 */
function firestoreRequest($endpoint, $method = 'GET', $bodyData = null) {
    $url = FIRESTORE_BASE_URL . $endpoint;
    $idToken = $_SESSION['admin_id_token'] ?? '';

    $headers = [
        'Content-Type: application/json'
    ];
    if (!empty($idToken)) {
        $headers[] = 'Authorization: Bearer ' . $idToken;
    }

    $ch = curl_init($url);
    curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
    curl_setopt($ch, CURLOPT_CUSTOMREQUEST, $method);
    curl_setopt($ch, CURLOPT_HTTPHEADER, $headers);
    curl_setopt($ch, CURLOPT_SSL_VERIFYPEER, false);

    if ($bodyData !== null) {
        curl_setopt($ch, CURLOPT_POSTFIELDS, json_encode($bodyData));
    }

    $response = curl_exec($ch);
    $httpCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);
    curl_close($ch);

    return [
        'code' => $httpCode,
        'data' => json_decode($response, true)
    ];
}

/**
 * Converte resposta bruta do Firestore em Array PHP limpo
 */
function parseFirestoreDocument($doc) {
    if (!isset($doc['fields'])) return null;

    $id = isset($doc['name']) ? basename($doc['name']) : '';
    $data = ['id' => $id];

    foreach ($doc['fields'] as $key => $val) {
        $data[$key] = parseFirestoreValue($val);
    }

    return $data;
}

function parseFirestoreValue($val) {
    if (isset($val['stringValue'])) return $val['stringValue'];
    if (isset($val['booleanValue'])) return (bool)$val['booleanValue'];
    if (isset($val['integerValue'])) return (int)$val['integerValue'];
    if (isset($val['doubleValue'])) return (float)$val['doubleValue'];
    if (isset($val['arrayValue']['values'])) {
        $arr = [];
        foreach ($val['arrayValue']['values'] as $v) {
            $arr[] = parseFirestoreValue($v);
        }
        return $arr;
    }
    if (isset($val['arrayValue']) && empty($val['arrayValue'])) return [];
    if (isset($val['mapValue']['fields'])) {
        $map = [];
        foreach ($val['mapValue']['fields'] as $k => $v) {
            $map[$k] = parseFirestoreValue($v);
        }
        return $map;
    }
    if (isset($val['nullValue'])) return null;
    return null;
}

/**
 * Converte Array PHP para o formato de campos do Firestore REST API
 */
function encodeFirestoreFields($data) {
    $fields = [];
    foreach ($data as $key => $val) {
        $fields[$key] = encodeFirestoreValue($val);
    }
    return ['fields' => $fields];
}

function encodeFirestoreValue($val) {
    if (is_bool($val)) return ['booleanValue' => $val];
    if (is_int($val)) return ['integerValue' => (string)$val];
    if (is_float($val)) return ['doubleValue' => $val];
    if (is_null($val)) return ['nullValue' => null];
    if (is_string($val)) return ['stringValue' => $val];
    if (is_array($val)) {
        // Se for array indexado (lista)
        if (array_keys($val) === range(0, count($val) - 1)) {
            $values = [];
            foreach ($val as $v) {
                $values[] = encodeFirestoreValue($v);
            }
            return ['arrayValue' => ['values' => $values]];
        } else {
            // Array associativo (map)
            $mapFields = [];
            foreach ($val as $k => $v) {
                $mapFields[$k] = encodeFirestoreValue($v);
            }
            return ['mapValue' => ['fields' => $mapFields]];
        }
    }
    return ['stringValue' => (string)$val];
}

/**
 * Funções auxiliares para buscar coleções e documentos no Firestore
 */
function getFirestoreCollection($collectionPath) {
    $res = firestoreRequest('/' . $collectionPath);
    if ($res['code'] === 200 && isset($res['data']['documents'])) {
        $list = [];
        foreach ($res['data']['documents'] as $doc) {
            $parsed = parseFirestoreDocument($doc);
            if ($parsed) $list[] = $parsed;
        }
        return $list;
    }
    return [];
}

function getFirestoreDocument($collectionPath, $docId) {
    $res = firestoreRequest('/' . $collectionPath . '/' . $docId);
    if ($res['code'] === 200) {
        return parseFirestoreDocument($res['data']);
    }
    return null;
}

function saveFirestoreDocument($collectionPath, $docId, $data) {
    $payload = encodeFirestoreFields($data);
    $res = firestoreRequest('/' . $collectionPath . '/' . $docId, 'PATCH', $payload);
    return $res['code'] === 200;
}

function deleteFirestoreDocument($collectionPath, $docId) {
    $res = firestoreRequest('/' . $collectionPath . '/' . $docId, 'DELETE');
    return ($res['code'] === 200 || $res['code'] === 204);
}

/**
 * Verificação de Autenticação na Sessão do Admin
 */
function checkAdminAuth() {
    if (empty($_SESSION['admin_logged_in']) || empty($_SESSION['admin_uid'])) {
        header('Location: login.php');
        exit;
    }
}
