# syntax=docker/dockerfile:1
# Frontend « Délices du Pays » : build Vite puis service statique nginx.
# nginx relaie aussi /api et /kds vers le backend : le navigateur reste sur
# une seule origine (pas de CORS, fonctionne depuis un téléphone).

FROM node:22-alpine AS build
WORKDIR /app

# Dépendances d'abord : la couche est réutilisée tant que le lockfile ne change pas.
COPY package.json package-lock.json ./
RUN npm ci

COPY . .
# VITE_API_URL reste vide : les appels partent en relatif et sont relayés par nginx.
ARG VITE_API_URL=
ENV VITE_API_URL=$VITE_API_URL
RUN npm run build

FROM nginx:1.27-alpine AS runtime
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html

EXPOSE 80
HEALTHCHECK --interval=30s --timeout=3s --start-period=5s --retries=3 \
  CMD wget -qO- http://127.0.0.1/ >/dev/null || exit 1
