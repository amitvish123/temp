FROM golang:1.23 as builder
ARG WORK_DIR

WORKDIR /app
COPY ${WORK_DIR}/ /app/
RUN go mod download
ENV GOCACHE /app
RUN CGO_ENABLED=0 GOOS=linux go build -a -installsuffix cgo -o golang-executable

FROM scratch
ARG WORK_DIR

COPY --from=builder /app/golang-executable /golang-executable
COPY ${WORK_DIR}/resources /resources
EXPOSE 8080
CMD ["/golang-executable"]
