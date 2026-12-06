# Image Annotation Dataset Builder

A full-stack web application for creating, organizing, annotating, and exporting custom image datasets for computer vision and machine learning workflows. Built with Java, Spring Boot, PostgreSQL, and Thymeleaf, the application combines manual image annotation with AI-assisted image description generation through OpenRouter.

## Overview

Preparing image datasets often requires collecting images, writing descriptions, assigning labels, marking regions of interest, and packaging the results into a consistent format. This project brings those steps together in a single browser-based application.

Users can create separate datasets, upload individual images or ZIP archives, add descriptive metadata, draw bounding boxes directly on images, and export the resulting datasets as structured JSON or ZIP archives containing images and annotations. The AI integration helps reduce the manual effort involved in writing image descriptions while allowing users to review and edit the generated text.

The application focuses on dataset preparation rather than training machine learning models.

## Features

| Feature | Description |
| --- | --- |
| User accounts | Register, log in, and log out using Spring Security and BCrypt password hashing. |
| Dataset management | Create, view, edit, and delete named datasets with descriptions. |
| Image uploads | Upload individual images or import JPG, JPEG, and PNG files from ZIP archives. |
| Dataset dashboard | Browse uploaded images and access their annotation pages. |
| Manual annotation | Add short descriptions, long descriptions, and comma-separated tags. |
| Visual annotation | Draw a bounding box directly over an image using an interactive HTML5 Canvas. |
| AI-assisted descriptions | Generate image descriptions through the OpenRouter API using the image and optional existing descriptions and tags. |
| Image management | View and delete uploaded images and update their annotations. |
| Dataset export | Export annotation metadata as JSON or package images and metadata together in a ZIP archive. |
| Persistent storage | Store relational data in PostgreSQL and image files on the local filesystem. |

## Technology Stack

| Layer | Technologies |
| --- | --- |
| Backend | Java 17, Spring Boot 3.1.4, Spring MVC |
| Frontend | Thymeleaf, HTML, CSS, Bootstrap 5.3.3, JavaScript |
| Image annotation | HTML5 Canvas, Pointer Events |
| Database | PostgreSQL, Spring Data JPA, Hibernate |
| Authentication | Spring Security, BCrypt |
| AI integration | OpenRouter API, Java HTTP Client |
| Data exchange | JSON, Jackson, ZIP archives |
| Build tool | Maven |

## How It Works

1. **Create an account** — Register and log in to access the dataset selection page.
2. **Create a dataset** — Give the dataset a name and an optional description.
3. **Upload images** — Select an individual image or a ZIP archive containing multiple images.
4. **Annotate images** — Add descriptions and tags, and draw a bounding box around a region of interest.
5. **Generate descriptions with AI** — Optionally request an AI-generated description, review it, and save the annotation.
6. **Export the dataset** — Download JSON metadata or a ZIP archive containing the images and an `annotations.json` file.

## Application Architecture

The project follows a layered Spring Boot architecture, separating HTTP request handling, business logic, persistence, and presentation.

```mermaid
flowchart TD
    A[Browser: Thymeleaf and JavaScript] --> B[Spring MVC Controllers]
    B --> C[Service Layer]
    C --> D[Spring Data JPA Repositories]
    D --> E[(PostgreSQL)]
    C --> F[Local Image Storage]
    B --> D
    C --> G[OpenRouter API]
```

- **Controllers:** Handle web requests, form submissions, dataset operations, and API exports.
- **Services:** Implement user management, dataset and image operations, annotation persistence, file storage, and AI integration.
- **Repositories:** Provide database access through Spring Data JPA.
- **Models:** Define relational entities and their associations.
- **Frontend:** Uses server-rendered Thymeleaf templates and JavaScript for interactive image annotation and AI requests.

### Data Model

```mermaid
erDiagram
    USER ||--o{ DATASET : owns
    USER ||--o{ IMAGE : uploads
    DATASET ||--o{ IMAGE : contains
    IMAGE ||--o| ANNOTATION : has
```

| Entity | Purpose |
| --- | --- |
| `User` | Account and authentication information. |
| `Dataset` | Dataset name, description, creation date, and owner. |
| `ImageEntity` | Image filename, storage path, upload date, user, and dataset association. |
| `Annotation` | Short and long descriptions, tags, and bounding-box coordinates. |

The current data model supports one annotation record and one bounding box per image.

## AI-Assisted Image Descriptions

The `OpenAiService` integrates with OpenRouter's chat completions API. Despite its class name, the service communicates with OpenRouter rather than directly with OpenAI.

The application encodes the uploaded image as a data URL and sends it to a configured vision-capable model, together with a prompt and any existing short description or tags. The model is instructed to return a concise description of one or two sentences. The result is returned to the annotation interface for review.

This feature assists with image captioning; it does not automatically detect objects or generate bounding boxes. Images submitted for AI generation are sent to an external service.

## Dataset Export Format

Annotations are exported as a JSON array. Tags are converted from comma-separated text into an array, and bounding-box coordinates are grouped into a nested object.

Example output (illustrative):

```json
[
  {
    "image": "cat.jpg",
    "shortDescription": "A cat sitting on grass",
    "longDescription": "A domestic cat sits on green grass in an outdoor setting.",
    "tags": ["cat", "animal", "outdoor"],
    "boundingBox": {
      "x": 120,
      "y": 80,
      "width": 240,
      "height": 300
    }
  }
]
```

A ZIP export contains the image files alongside the annotation metadata:

```text
dataset-1.zip
├── cat.jpg
├── dog.png
└── annotations.json
```

The custom JSON format can be used as input for downstream data-processing pipelines or converted into formats required by machine learning frameworks. Native COCO, YOLO, and Pascal VOC exports are not currently implemented.

## Getting Started

### Prerequisites

- Java Development Kit (JDK) 17
- Apache Maven
- PostgreSQL
- An OpenRouter API key and vision-capable model (optional, for AI descriptions)

### 1. Open the project

Download or clone the repository and navigate to the `veb` directory containing `pom.xml`.

```bash
cd veb
```

### 2. Create the database

Run the following SQL using PostgreSQL:

```sql
CREATE DATABASE datasetdb;
```

### 3. Configure the application

Update `src/main/resources/application.properties`. Replace the existing credential settings with environment-variable references rather than storing secrets in source control:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/datasetdb
spring.datasource.username=${DB_USERNAME:postgres}
spring.datasource.password=${DB_PASSWORD}

spring.jpa.hibernate.ddl-auto=update

openrouter.api.key=${OPENROUTER_API_KEY:}
openrouter.model=${OPENROUTER_MODEL:}

server.port=8080
file.upload-dir=uploads
```

Set the environment variables before starting the application. For example, on Linux or macOS:

```bash
export DB_USERNAME=postgres
export DB_PASSWORD='your_database_password'
export OPENROUTER_API_KEY='your_openrouter_api_key'
export OPENROUTER_MODEL='your_vision_capable_model_id'
```

On Windows PowerShell, use `$env:DB_PASSWORD = 'your_database_password'` and the same syntax for the other variables.

Hibernate is configured to update the database schema automatically. The upload directory is relative to the application's working directory.

### 4. Build and run

```bash
mvn clean package
mvn spring-boot:run
```

### 5. Open the application

Visit [http://localhost:8080/register](http://localhost:8080/register), create an account, and log in to start building a dataset.

## Main Endpoints

| Method | Endpoint | Description |
| --- | --- | --- |
| GET / POST | `/register` | Register a user |
| GET / POST | `/login` | Display login form / authenticate |
| GET | `/datasets` | List datasets |
| GET / POST | `/datasets/create` | Create a dataset |
| GET / POST | `/datasets/{id}/edit` | Edit a dataset |
| POST | `/datasets/{id}/delete` | Delete a dataset |
| GET | `/dashboard/{datasetId}` | View dataset images |
| GET / POST | `/upload/{datasetId}` | Upload images |
| GET | `/image/{id}` | View image and annotation form |
| POST | `/image/{id}/annotate` | Save an annotation |
| POST | `/image/{id}/delete` | Delete an image |
| GET | `/file/{id}` | Retrieve an image file |
| GET | `/api/datasets/{datasetId}/export` | Export dataset JSON |
| GET | `/api/datasets/{datasetId}/export-zip` | Export dataset ZIP |
| GET | `/api/export` | Export all image metadata |
| GET | `/api/export-zip` | Export all images and metadata |
| POST | `/api/generate-long-description/{imageId}` | Generate an AI-assisted description |

## Project Structure

```text
veb/
├── pom.xml
├── README.md
└── src/main/
    ├── java/com/example/veb/
    │   ├── WebApplication.java
    │   ├── config/          # Authentication and security configuration
    │   ├── controller/      # MVC controllers and API endpoints
    │   ├── model/           # JPA entities
    │   ├── repository/      # Database repositories
    │   └── service/         # Business logic, storage, AI integration
    └── resources/
        ├── application.properties
        ├── static/js/
        │   └── bbox.js      # Interactive bounding-box drawing
        └── templates/       # Thymeleaf pages and shared fragments
```

## Current Limitations and Future Improvements

The application is a local-development project. Potential improvements include:

- Support for multiple bounding boxes and object-level class labels per image.
- Native YOLO, COCO, and Pascal VOC export formats.
- Dataset search, filtering, annotation progress tracking, and train/validation/test splits.
- Automated object detection and additional annotation types such as segmentation polygons.
- Stronger upload validation, archive size limits, automated tests, and production deployment configuration.
- Authentication and ownership checks for all API endpoints and dataset operations, along with CSRF protection.

**Security note:** The current security configuration permits unauthenticated access to `/api/**` and disables CSRF protection. The global export endpoints retrieve images across datasets. Do not expose this version to the public internet or use it with sensitive datasets until authorization and other security controls are strengthened. Keep database credentials and API keys out of version control.

## What This Project Demonstrates

This project brings together full-stack Java development, relational database design, authentication, interactive browser-based annotation, multipart file handling, archive processing, JSON serialization, and external multimodal AI integration in a practical dataset preparation workflow.
