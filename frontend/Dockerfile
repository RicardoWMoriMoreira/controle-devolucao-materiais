FROM node:24-alpine AS build

WORKDIR /workspace

COPY package.json package-lock.json ./
RUN npm ci

COPY . .
RUN npm run check

FROM nginx:stable-alpine

# Modulos nao utilizados pelo frontend.
RUN apk del nginx-module-xslt nginx-module-njs nginx-module-image-filter \
    && apk upgrade --no-cache zlib

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /workspace/dist/ /usr/share/nginx/html/

EXPOSE 80
