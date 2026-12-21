# Minimal client for `vectorcraft-cli mcp --headless` (MCP over stdio): one persistent VectorCraft session.
import json, subprocess, itertools
class VC:
    def __init__(self, read_roots, write_roots):
        args = ['vectorcraft-cli', 'mcp', '--headless']
        for r in read_roots: args += ['--automation-read-root', r]
        for r in write_roots: args += ['--automation-write-root', r]
        self.p = subprocess.Popen(args,
                              stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.DEVNULL, text=True, bufsize=1)
        self.n = itertools.count(1)
        self.rpc('initialize', {'protocolVersion': '2024-11-05', 'capabilities': {}, 'clientInfo': {'name': 'beom-tools', 'version': '1'}})
        self.p.stdin.write(json.dumps({'jsonrpc': '2.0', 'method': 'notifications/initialized'}) + '\n')
    def rpc(self, method, params):
        i = next(self.n); self.p.stdin.write(json.dumps({'jsonrpc': '2.0', 'id': i, 'method': method, 'params': params}) + '\n')
        while True:
            m = json.loads(self.p.stdout.readline())
            if m.get('id') == i:
                if 'error' in m: raise RuntimeError(m['error'])
                return m['result']
    def tool(self, name, args):
        r = self.rpc('tools/call', {'name': name, 'arguments': args})
        txt = ''.join(c.get('text', '') for c in r.get('content', []))
        if r.get('isError'): raise RuntimeError(txt[:2000])
        try: return json.loads(txt)
        except Exception: return txt
    def cmd(self, command, params=None):
        return self.tool('run_command', {'command': command, 'params': params or {}})
    def close(self): self.p.stdin.close(); self.p.wait(10)
