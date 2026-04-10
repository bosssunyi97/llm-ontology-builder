#FROM image.onecode.cmict.cloud/scaffoldsaasgov/nginx-unprivileged:1.23.4-alpine
#国产适配nginx镜像本地打包
FROM image.onecode.cmict.cloud/library/nginx:1.29.0
ADD ./dist/ /usr/share/nginx/html
COPY ./nginx/default.conf /etc/nginx/conf.d/default.conf
CMD ["nginx","-g","daemon off;"]
