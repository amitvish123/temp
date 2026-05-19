FROM node:22-alpine3.19 AS build  
ARG WORK_DIR
WORKDIR /app

ENV NODE_OPTIONS "--max-old-space-size=3096"
ENV NPM_CONFIG_PREFIX=/app/.npm-global
ENV PATH=$PATH:/app/.npm-global/bin

RUN chown -R node:node /app

USER node

COPY --chown=node:node build/ui/nginx.conf .
COPY --chown=node:node ${WORK_DIR} .
RUN npm install

WORKDIR /app/apps/pf-ui
RUN npm run build

# Create runtime image
FROM nginx:mainline-alpine 
ENV WEB_DIR=/var/web

RUN mkdir -p ${WEB_DIR}

COPY --from=build /app/dist ${WEB_DIR}/
COPY --from=build /app/nginx.conf /etc/nginx/conf.d/default.conf