# ResMed File Share API

A lightweight file-sharing REST API built with Spring Boot that allows users to upload, download, and list files through RESTful endpoints.

## Design Decisions and Assumptions

### Architecture
- Built using Spring Boot for rapid development and robust production features
- RESTful API design for standard HTTP method usage
- Stateless architecture - no session management required
- File metadata stored in JSON for simplicity and portability

### Storage Strategy
- Files stored on local filesystem with UUID-based names
- Metadata stored in JSON file for persistence
- Separate storage of files and metadata for better management
- Files stored with original names prefixed with UUID to prevent collisions

### Security Assumptions
- API assumed to run in a trusted environment
- No authentication/authorization implemented
- File types not restricted
- Assumes single-instance deployment (no distributed storage)

### Limitations
- Maximum file size: 20MB
- Local filesystem storage only
- No file type validation
- No concurrent access handling
- Single instance deployment only

### Error Handling
- HTTP status codes for error communication
- Structured error responses in JSON format
- Global exception handling for consistent error reporting
- Detailed error messages for client debugging

## API Endpoints

### Upload File
- **POST** `/files/upload`
- Multipart form data with "file" field
- Returns file metadata including ID
- Status: 201 Created on success

### List Files
- **GET** `/files`
- Returns array of file metadata
- Status: 200 OK

### Download File
- **GET** `/files/{id}`
- Returns file content as attachment
- Status: 200 OK or 404 Not Found

## Technical Requirements

- Java 17 or higher
- Maven 3.6+
- Available disk space for file storage

## Project Structure
```
src/
├── main/
│   ├── java/
│   │   └── com/resmed/fileshare/
│   │       ├── controller/
│   │       ├── service/
│   │       ├── model/
│   │       └── exception/
│   └── resources/
│       └── application.properties
└── test/
    ├── java/
    │   └── com/resmed/fileshare/
    │       ├── controller/
    │       └── service/
    └── resources/
        └── application.properties
```

## Quick Start

1. Clone the repository:
```bash
git clone <repository-url>
cd resmed-file-api
```

2. Build the project:
```bash
mvn clean install
```

3. Run the application:
```bash
mvn spring-boot:run
```

4. Test the API:
```bash
# Upload a file
curl -F "file=@sample.txt" http://localhost:8080/files/upload

# List all files
curl http://localhost:8080/files

# Download a file (replace {id} with actual file ID)
curl -O http://localhost:8080/files/{id}
```

## Configuration

Application properties (`application.properties`):
```properties
# File size limits
spring.servlet.multipart.max-file-size=20MB
spring.servlet.multipart.max-request-size=20MB

# Upload directory
file.upload.dir=uploads
```

## Testing

Run unit tests:
```bash
mvn test
```

Tests cover:
- File upload/download operations
- Error scenarios
- Metadata management
- Edge cases
