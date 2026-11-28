(function () {
  if (window.__webnestRemoteConsoleLoaded) return;
  window.__webnestRemoteConsoleLoaded = true;

  var logs = [];
  var netLogs = [];
  var MAX_LOGS = 200;

  function formatArg(arg) {
    if (arg === undefined) return 'undefined';
    if (arg === null) return 'null';
    if (typeof arg === 'string') return arg;
    if (arg instanceof Error) return (arg.name || 'Error') + ': ' + (arg.message || '');
    if (typeof arg === 'object') {
      try { return JSON.stringify(arg, null, 2); } catch (_) { return String(arg); }
    }
    return String(arg);
  }

  function pushLog(level, args) {
    var msg = [];
    for (var i = 0; i < args.length; i++) msg.push(formatArg(args[i]));
    var now = new Date();
    var ts = now.toTimeString().slice(0, 8);
    logs.push({ level: level, text: msg.join(' '), time: ts });
    if (logs.length > MAX_LOGS) logs.shift();
    if (typeof renderLogs === 'function') renderLogs();
  }

  function pushNet(entry) {
    netLogs.push(entry);
    if (netLogs.length > 100) netLogs.shift();
    if (typeof renderNet === 'function') renderNet();
  }

  var origConsole = {
    log: console.log ? console.log.bind(console) : function () {},
    info: console.info ? console.info.bind(console) : function () {},
    warn: console.warn ? console.warn.bind(console) : function () {},
    error: console.error ? console.error.bind(console) : function () {},
    clear: console.clear ? console.clear.bind(console) : function () {}
  };

  console.log = function () { pushLog('log', arguments); origConsole.log.apply(console, arguments); };
  console.info = function () { pushLog('info', arguments); origConsole.info.apply(console, arguments); };
  console.warn = function () { pushLog('warn', arguments); origConsole.warn.apply(console, arguments); };
  console.error = function () { pushLog('error', arguments); origConsole.error.apply(console, arguments); };
  console.clear = function () { logs.length = 0; origConsole.clear(); if (typeof renderLogs === 'function') renderLogs(); };

  window.addEventListener('error', function (e) {
    var loc = e.filename ? (' (' + e.filename.split('/').pop() + ':' + (e.lineno || 0) + ')') : '';
    pushLog('error', [(e.message || 'Uncaught Error') + loc]);
  });

  window.addEventListener('unhandledrejection', function (e) {
    pushLog('error', ['Unhandled Promise: ' + formatArg(e.reason)]);
  });

  if (window.fetch) {
    var origFetch = window.fetch;
    window.fetch = function (input, init) {
      var method = (init && init.method) ? init.method.toUpperCase() : 'GET';
      var url = typeof input === 'string' ? input : (input && input.url ? input.url : '');
      var start = Date.now();
      return origFetch.apply(this, arguments).then(function (res) {
        pushNet({ method: method, url: url, status: res.status, ms: Date.now() - start });
        return res;
      }).catch(function (err) {
        pushNet({ method: method, url: url, status: 'ERR', ms: Date.now() - start });
        throw err;
      });
    };
  }

  var origOpen = XMLHttpRequest.prototype.open;
  var origSend = XMLHttpRequest.prototype.send;
  XMLHttpRequest.prototype.open = function (method, url) {
    this.__wnMeta = { method: String(method || 'GET').toUpperCase(), url: String(url || '') };
    return origOpen.apply(this, arguments);
  };
  XMLHttpRequest.prototype.send = function () {
    var xhr = this;
    var start = Date.now();
    xhr.addEventListener('loadend', function () {
      if (xhr.__wnMeta && xhr.__wnMeta.url.indexOf('/__webnest/') === -1) {
        pushNet({ method: xhr.__wnMeta.method, url: xhr.__wnMeta.url, status: xhr.status || 'ERR', ms: Date.now() - start });
      }
    });
    return origSend.apply(this, arguments);
  };

  var renderLogs = null;
  var renderNet = null;

  function mountUi() {
    if (!document.body) return;
    var host = document.createElement('div');
    host.id = '__webnest_remote_console_host';
    host.style.cssText = 'position:fixed;z-index:2147483647;bottom:0;right:0;pointer-events:none;';
    document.body.appendChild(host);

    var root = host.attachShadow ? host.attachShadow({ mode: 'open' }) : host;
    var style = document.createElement('style');
    style.textContent =
      '*{box-sizing:border-box;font-family:ui-monospace,SFMono-Regular,Menlo,monospace;}' +
      '.fab{pointer-events:auto;position:fixed;bottom:16px;right:16px;width:46px;height:46px;border-radius:23px;background:#4F46E5;color:#fff;border:none;font-weight:700;font-size:13px;box-shadow:0 6px 18px rgba(0,0,0,0.28);cursor:pointer;display:flex;align-items:center;justify-content:center;}' +
      '.fab.has-err{background:#DC2626;}' +
      '.panel{pointer-events:auto;position:fixed;left:0;right:0;bottom:0;height:52vh;background:#16181F;color:#E5E7EB;border-top-left-radius:18px;border-top-right-radius:18px;box-shadow:0 -8px 28px rgba(0,0,0,0.4);display:none;flex-direction:column;overflow:hidden;}' +
      '.panel.open{display:flex;}' +
      '.tabs{display:flex;align-items:center;background:#1E212B;padding:6px 8px;gap:6px;border-bottom:1px solid #2D3242;}' +
      '.tab{background:transparent;color:#9CA3AF;border:none;padding:6px 10px;border-radius:999px;font-size:12px;cursor:pointer;}' +
      '.tab.active{background:#4F46E5;color:#fff;font-weight:600;}' +
      '.spacer{flex:1;}' +
      '.close{background:#2B3040;color:#E5E7EB;border:none;border-radius:999px;padding:5px 10px;font-size:12px;cursor:pointer;}' +
      '.body{flex:1;overflow-y:auto;padding:8px 10px;font-size:12px;line-height:1.4;}' +
      '.row{padding:6px 8px;border-bottom:1px solid #252936;white-space:pre-wrap;word-break:break-word;}' +
      '.row.warn{background:rgba(245,158,11,0.12);color:#FCD34D;}' +
      '.row.error{background:rgba(239,68,68,0.16);color:#FCA5A5;}' +
      '.row.info{color:#93C5FD;}' +
      '.ts{color:#6B7280;margin-right:6px;font-size:11px;}' +
      '.repl{display:flex;gap:6px;padding:8px;background:#1E212B;border-top:1px solid #2D3242;}' +
      '.repl input{flex:1;background:#111319;color:#F3F4F6;border:1px solid #2D3242;border-radius:999px;padding:7px 12px;font-size:12px;outline:none;}' +
      '.repl button{background:#4F46E5;color:#fff;border:none;border-radius:999px;padding:7px 14px;font-size:12px;font-weight:600;cursor:pointer;}';
    root.appendChild(style);

    var fab = document.createElement('button');
    fab.className = 'fab';
    fab.textContent = '</>';
    fab.title = 'WebNest Debug Console';

    var panel = document.createElement('div');
    panel.className = 'panel';

    var tabsBar = document.createElement('div');
    tabsBar.className = 'tabs';

    var activeTab = 'console';
    var body = document.createElement('div');
    body.className = 'body';

    var repl = document.createElement('div');
    repl.className = 'repl';
    var input = document.createElement('input');
    input.placeholder = '> Evaluate JavaScript...';
    var runBtn = document.createElement('button');
    runBtn.textContent = 'Run';
    var clearBtn = document.createElement('button');
    clearBtn.textContent = 'Clear';
    clearBtn.style.background = '#374151';
    repl.appendChild(input);
    repl.appendChild(runBtn);
    repl.appendChild(clearBtn);

    function execInput() {
      var code = input.value.trim();
      if (!code) return;
      input.value = '';
      pushLog('info', ['> ' + code]);
      try {
        var res = (0, eval)(code);
        pushLog('log', ['<', res]);
      } catch (err) {
        pushLog('error', [err]);
      }
    }
    runBtn.onclick = execInput;
    input.addEventListener('keydown', function (e) { if (e.key === 'Enter') execInput(); });
    clearBtn.onclick = function () { logs.length = 0; netLogs.length = 0; render(); };

    var tabDefs = [
      { id: 'console', label: 'Console' },
      { id: 'network', label: 'Network' },
      { id: 'info', label: 'DOM / Storage' }
    ];
    var tabEls = {};
    tabDefs.forEach(function (t) {
      var b = document.createElement('button');
      b.className = 'tab' + (t.id === activeTab ? ' active' : '');
      b.textContent = t.label;
      b.onclick = function () {
        activeTab = t.id;
        Object.keys(tabEls).forEach(function (k) {
          tabEls[k].className = 'tab' + (k === activeTab ? ' active' : '');
        });
        repl.style.display = activeTab === 'console' ? 'flex' : 'none';
        render();
      };
      tabEls[t.id] = b;
      tabsBar.appendChild(b);
    });

    var spacer = document.createElement('div');
    spacer.className = 'spacer';
    tabsBar.appendChild(spacer);

    var closeBtn = document.createElement('button');
    closeBtn.className = 'close';
    closeBtn.textContent = 'Hide';
    closeBtn.onclick = function () { panel.classList.remove('open'); };
    tabsBar.appendChild(closeBtn);

    panel.appendChild(tabsBar);
    panel.appendChild(body);
    panel.appendChild(repl);

    fab.onclick = function () {
      panel.classList.toggle('open');
      render();
    };

    root.appendChild(fab);
    root.appendChild(panel);

    function esc(s) {
      return String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
    }

    renderLogs = function () {
      var hasErr = logs.some(function (l) { return l.level === 'error'; });
      fab.className = hasErr ? 'fab has-err' : 'fab';
      if (activeTab !== 'console' || !panel.classList.contains('open')) return;
      body.innerHTML = logs.length === 0
        ? '<div class="row" style="color:#9CA3AF">No console output yet.</div>'
        : logs.map(function (l) {
            return '<div class="row ' + l.level + '"><span class="ts">' + esc(l.time) + '</span>' + esc(l.text) + '</div>';
          }).join('');
      body.scrollTop = body.scrollHeight;
    };

    renderNet = function () {
      if (activeTab !== 'network' || !panel.classList.contains('open')) return;
      body.innerHTML = netLogs.length === 0
        ? '<div class="row" style="color:#9CA3AF">No fetch/XHR requests recorded yet.</div>'
        : netLogs.slice().reverse().map(function (n) {
            var cls = (n.status === 'ERR' || Number(n.status) >= 400) ? 'error' : 'info';
            return '<div class="row ' + cls + '"><b>' + esc(n.status) + '</b> ' + esc(n.method) + ' ' + esc(n.url) + ' <span class="ts">(' + n.ms + 'ms)</span></div>';
          }).join('');
    };

    function renderInfo() {
      var lsKeys = [];
      try {
        for (var i = 0; i < localStorage.length; i++) {
          var k = localStorage.key(i);
          lsKeys.push(k + ' = ' + String(localStorage.getItem(k)).slice(0, 120));
        }
      } catch (_) {}
      body.innerHTML =
        '<div class="row info"><b>Viewport:</b> ' + window.innerWidth + ' x ' + window.innerHeight + ' (dpr ' + (window.devicePixelRatio || 1) + ')</div>' +
        '<div class="row"><b>URL:</b> ' + esc(location.href) + '</div>' +
        '<div class="row"><b>Title:</b> ' + esc(document.title) + '</div>' +
        '<div class="row"><b>DOM Nodes:</b> ' + document.getElementsByTagName('*').length + '</div>' +
        '<div class="row"><b>User Agent:</b> ' + esc(navigator.userAgent) + '</div>' +
        '<div class="row"><b>localStorage (' + lsKeys.length + '):</b>\n' + esc(lsKeys.join('\n') || '(empty)') + '</div>';
    }

    function render() {
      if (activeTab === 'console') renderLogs();
      else if (activeTab === 'network') renderNet();
      else renderInfo();
    }
    renderLogs();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', mountUi);
  } else {
    mountUi();
  }
})();
