# Build stage
FROM node:24-slim AS builder
WORKDIR /app
COPY package*.json ./
RUN npm install
COPY . .
RUN npm run build

# Runtime stage
FROM node:24-slim
WORKDIR /app
RUN npm install -g serve
COPY --from=builder /app/build ./build
COPY env-runtime.sh ./env-runtime.sh
RUN chmod +x ./env-runtime.sh
EXPOSE 3000
CMD ["./env-runtime.sh"]
