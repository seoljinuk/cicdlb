FROM nginx:alpine

# templates 폴더의 *.template 파일은 컨테이너가 시작될 때
# 환경 변수(${S3_IMAGE_URL})가 채워져 /etc/nginx/conf.d/default.conf로 만들어집니다.
COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY dist/ /usr/share/nginx/html/

EXPOSE 80
