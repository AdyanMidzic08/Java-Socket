# NWT HTTP Client

A minimal HTTP/1.1 client written in plain Java. It uses raw TCP sockets instead of an HTTP library, so requests and responses are written and parsed by hand. The project was created for the NWT course.

## Features

- Downloads a resource from an `http://` URL and saves it to a file, like a tiny `wget`
- Builds and sends HTTP requests directly over a `java.net.Socket`
- Parses the status line, headers and body of a response
- Reads the response body as raw bytes based on the `Content-Length` header, so binary files such as JPEG images are saved correctly
- Packages into a single executable JAR

## Project Structure

```text
.
├── pom.xml                 Parent POM
└── http
    ├── common              Shared protocol classes (http-common)
    │   └── HttpMessage, HttpRequest, HttpResponse
    ├── client              Command-line application (http-client)
    │   └── HttpClient
    └── server              HTTP server, work in progress (http-server)
        └── HttpServer
```

| Class | Purpose |
|-------|---------|
| `HttpMessage` | Abstract base class: sends and receives the start line, headers and body |
| `HttpRequest` | HTTP request built on `HttpMessage` |
| `HttpResponse` | HTTP response built on `HttpMessage` |
| `HttpClient` | Entry point: sends a `GET` request for the given URL and writes the response body to a file |
| `HttpServer` | Listens on port 8080 and accepts connections; request handling is not implemented yet |

## Requirements

- JDK 17 or newer
- Apache Maven 3

## Build

Run from the repository root:

```bash
mvn clean package
```

This creates the executable JAR at `http/client/target/wget.jar`.

## Usage

```bash
java -jar http/client/target/wget.jar <url> <target-file>
```

Example that downloads a JPEG image:

```bash
java -jar http/client/target/wget.jar http://45.90.99.63:8080/ download.jpg
```

The response body is written to `<target-file>` and also printed to the console.

## Limitations

- Only plain HTTP is supported, not HTTPS.
- Redirects are not followed.
- Responses must include a `Content-Length` header, so chunked transfer encoding is not supported.
- The URL must contain a path (at least `/`), otherwise the request line is invalid.
- The server module only accepts connections and does not answer requests yet.
