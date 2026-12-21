FROM node:22-alpine AS build
WORKDIR /src
ARG BUILD_NUMBER=1
ARG OFFLINE_BUILD=0
ENV BUILD_NUMBER=${BUILD_NUMBER}
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm \
    if [ "$OFFLINE_BUILD" = "1" ]; then \
      npm ci --offline; \
    else \
      npm ci --offline || npm ci; \
    fi
COPY . .
RUN npm run build

FROM nginx:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /src/dist /usr/share/nginx/html
EXPOSE 80 443
