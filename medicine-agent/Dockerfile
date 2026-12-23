ARG PYTHON_RUNTIME_IMAGE=public.ecr.aws/docker/library/python:3.11-slim
FROM ${PYTHON_RUNTIME_IMAGE}

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    TZ=Asia/Shanghai

WORKDIR /app

COPY requirements.txt /app/requirements.txt
RUN pip install --no-cache-dir --disable-pip-version-check -r /app/requirements.txt

COPY app /app/app

RUN addgroup --system --gid 10001 medicine \
    && adduser --system --uid 10001 --ingroup medicine --home /app medicine \
    && chown -R 10001:10001 /app

USER 10001:10001

EXPOSE 8090

CMD ["python", "-m", "uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8090"]
