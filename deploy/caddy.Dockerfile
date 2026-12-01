FROM node:22-alpine AS build
WORKDIR /app
COPY admin-react/package*.json ./
RUN npm ci
COPY admin-react/ ./
RUN npm run build

FROM caddy:2-alpine
COPY --from=build /app/dist /srv
COPY deploy/Caddyfile /etc/caddy/Caddyfile
