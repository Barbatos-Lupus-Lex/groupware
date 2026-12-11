FROM node:26.15.0-trixie-slim AS build
WORKDIR /workspace
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci
COPY . .
RUN npm run build

FROM nginx:1.30.8
COPY --from=build /workspace/dist/ /usr/share/nginx/html/
