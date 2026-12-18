# syntax=docker/dockerfile:1
FROM node:22-alpine AS build
WORKDIR /src
ARG BUILD_NUMBER=1
ENV BUILD_NUMBER=${BUILD_NUMBER}
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm \
    npm ci
COPY . .
RUN npm run build

FROM nginx:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /src/dist /usr/share/nginx/html
EXPOSE 80 443
