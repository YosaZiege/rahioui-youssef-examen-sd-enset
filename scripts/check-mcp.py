"""List and invoke a local MCP tool using the SSE transport."""

import argparse
import json
from urllib.parse import urljoin
from urllib.request import Request, urlopen


def events(stream):
    event, data = "message", []
    for raw in stream:
        line = raw.decode().rstrip("\r\n")
        if not line:
            if data:
                yield event, "\n".join(data)
            event, data = "message", []
        elif line.startswith("event:"):
            event = line[6:].lstrip()
        elif line.startswith("data:"):
            data.append(line[5:].lstrip())


def check(base_url, tool, identifier):
    sse_url = base_url.rstrip("/") + "/sse"
    with urlopen(Request(sse_url, headers={"Accept": "text/event-stream"}), timeout=10) as stream:
        incoming = events(stream)
        endpoint = next(value for kind, value in incoming if kind == "endpoint")
        message_url = urljoin(sse_url, endpoint)

        def send(method, params, request_id=None):
            body = {"jsonrpc": "2.0", "method": method, "params": params}
            if request_id is not None:
                body["id"] = request_id
            request = Request(message_url, json.dumps(body).encode(),
                              headers={"Content-Type": "application/json"})
            with urlopen(request, timeout=10):
                pass
            if request_id is None:
                return
            for kind, value in incoming:
                if kind == "message":
                    response = json.loads(value)
                    if response.get("id") == request_id:
                        if "error" in response:
                            raise RuntimeError(response["error"])
                        return response["result"]
            raise RuntimeError(f"Pas de réponse MCP pour {method}")

        handshake = send("initialize", {"protocolVersion": "2024-11-05", "capabilities": {},
                                        "clientInfo": {"name": "exam-smoke", "version": "1.0"}}, 1)
        print("MCP:", handshake["serverInfo"]["name"])
        send("notifications/initialized", {})
        names = [item["name"] for item in send("tools/list", {}, 2)["tools"]]
        print("tools/list:", ", ".join(names))
        if tool not in names:
            raise RuntimeError(f"Outil introuvable: {tool}")
        result = send("tools/call", {"name": tool, "arguments": {"id": identifier}}, 3)
        if result.get("isError"):
            raise RuntimeError(result)
        for item in result["content"]:
            if item["type"] == "text":
                print(f"tools/call {tool}: {item['text']}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("base_url")
    parser.add_argument("tool")
    parser.add_argument("id")
    args = parser.parse_args()
    check(args.base_url, args.tool, args.id)
