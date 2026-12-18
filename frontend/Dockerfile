FROM node:24.17.0-bookworm-slim AS build
WORKDIR /app
ENV NEXT_TELEMETRY_DISABLED=1
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci --no-audit --no-fund
COPY next.config.mjs tsconfig.json ./
COPY src/ ./src/
COPY public/ ./public/

# Next.js bakes its proxy destinations into the build, so supply internal DNS names here.
ARG USER_URL=http://user-service:8081
ARG ROOM_URL=http://room-service:8082
ARG BOOKING_URL=http://booking-service:8083
ARG NOTIFICATION_URL=http://notification-service:8084
ARG NEXT_PUBLIC_GOOGLE_CLIENT_ID
RUN npm run typecheck && npm run build

FROM node:24.17.0-bookworm-slim AS runtime
WORKDIR /app
ENV NODE_ENV=production NEXT_TELEMETRY_DISABLED=1
COPY --from=build --chown=node:node /app/package.json /app/package-lock.json /app/next.config.mjs ./
COPY --from=build --chown=node:node /app/node_modules ./node_modules/
COPY --from=build --chown=node:node /app/public ./public/
COPY --from=build --chown=node:node /app/.next ./.next/
USER node
EXPOSE 3000
CMD ["node", "node_modules/next/dist/bin/next", "start", "--hostname", "0.0.0.0", "--port", "3000"]
