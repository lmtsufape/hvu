import React, { useEffect, useMemo, useState } from "react";
import { useRouter } from "next/router";
import Select from "react-select";
import styles from "./index.module.css";
import ExcluirButton from "../ExcluirButton";
import { createAgendamento } from "../../../services/agendamentoService";
import { getTutoresEAnimaisPorOrigemFlat } from "../../../services/tutorService";

const normalizarStatus = (status) =>
	String(status || "")
		.normalize("NFD")
		.replace(/[\u0300-\u036f]/g, "")
		.toLowerCase()
		.trim();

const maskCPF = (cpf) => {
	if (!cpf) return "";
	return `***.${cpf.slice(4, 11)}-**`;
};

const ModalAgendamento = ({
	tutor,
	loadingTutor = false,
	selectedVaga,
	medico,
	isOpen,
	closeModal,
	descricaoCancelamento,
	setDescricaoCancelamento,
	handleCancelarConsulta,
	handleExcluirAgendamento,
	onAgendamentoCriado,
}) => {
	const router = useRouter();
	const [showAgendarForm, setShowAgendarForm] = useState(false);
	const [tutoresAnimais, setTutoresAnimais] = useState([]);
	const [loadingAnimais, setLoadingAnimais] = useState(false);
	const [selectedAnimalId, setSelectedAnimalId] = useState(null);
	const [isSubmitting, setIsSubmitting] = useState(false);
	const [agendarErro, setAgendarErro] = useState("");

	useEffect(() => {
		setShowAgendarForm(false);
		setSelectedAnimalId(null);
		setAgendarErro("");
	}, [isOpen, selectedVaga?.id]);

	useEffect(() => {
		if (!showAgendarForm || tutoresAnimais.length > 0) return;
		let active = true;
		setLoadingAnimais(true);
		getTutoresEAnimaisPorOrigemFlat("HVU")
			.then((data) => {
				if (active) setTutoresAnimais(Array.isArray(data) ? data : []);
			})
			.catch((error) => {
				console.error("Erro ao buscar tutores e animais:", error);
				if (active) setAgendarErro("Não foi possível carregar a lista de pacientes.");
			})
			.finally(() => {
				if (active) setLoadingAnimais(false);
			});
		return () => {
			active = false;
		};
	}, [showAgendarForm, tutoresAnimais.length]);

	const animalOptions = useMemo(
		() =>
			tutoresAnimais.map((item) => ({
				value: item.animalId,
				label: `${item.animalNome} - ${item.tutorNome || "Sem Tutor"} - ${
					maskCPF(item.tutorCpf) || "CPF Não Informado"
				}`,
			})),
		[tutoresAnimais]
	);

	if (!isOpen) return null;

	const temAgendamento = Boolean(selectedVaga?.agendamento);
	const statusNormalizado = normalizarStatus(selectedVaga?.status);
	const vagaDisponivel = !temAgendamento && statusNormalizado === "disponivel";

	const handleConfirmarAgendamento = async () => {
		if (isSubmitting || !selectedVaga?.id) return;
		if (!selectedAnimalId) {
			setAgendarErro("Selecione um paciente para agendar nesta vaga.");
			return;
		}
		setIsSubmitting(true);
		setAgendarErro("");
		try {
			await createAgendamento(
				{
					animal: { id: selectedAnimalId },
					dataVaga: selectedVaga.dataHora,
					status: "Agendado",
					tipoEspecial: false,
				},
				selectedVaga.id
			);
			setShowAgendarForm(false);
			setSelectedAnimalId(null);
			if (onAgendamentoCriado) {
				onAgendamentoCriado();
			} else {
				closeModal();
			}
		} catch (error) {
			console.error("Erro ao agendar nesta vaga:", error);
			const msg =
				error?.response?.data?.message ||
				error?.response?.data?.error ||
				"Não foi possível agendar nesta vaga. Tente novamente.";
			setAgendarErro(msg);
		} finally {
			setIsSubmitting(false);
		}
	};

	const tutorExibido = temAgendamento
		? loadingTutor
			? "Carregando..."
			: tutor?.nome || "Não informado"
		: "Vaga disponível";

	return (
		<div>
			<div className={styles.modalOverlay}>
				<div className={styles.modal}>
					<div className={styles.modalContent}>
						<div className={styles.container1}>
							<div className={styles.box}>
								<div className={styles.title}>
									{selectedVaga?.agendamento?.animal?.nome ||
										(vagaDisponivel ? "Vaga disponível" : selectedVaga?.status || "Vaga")}
								</div>
								<div className={styles.subtitle}>
									{selectedVaga?.agendamento?.animal?.raca?.especie?.nome ||
										selectedVaga?.tipoConsulta?.tipo ||
										""}
								</div>
							</div>
							<div className={styles.div_button1}>
								<button
									type="button"
									onClick={closeModal}
									className={styles.button_close_modal}
								>
									X
								</button>
							</div>
						</div>
						<div className={styles.container2}>
							{temAgendamento && (
								<div className={styles.box}>
									<div className={styles.title}>Tutor</div>
									<div className={styles.subtitle}>{tutorExibido}</div>
								</div>
							)}
							<div className={styles.box}>
								<div className={styles.title}>Especialidade</div>
								<div className={styles.subtitle}>
									{selectedVaga?.especialidade?.nome || "Não informada"}
								</div>
							</div>
							<div className={styles.box}>
								<div className={styles.title}>Médico</div>
								<div className={styles.subtitle}>{medico || "Não informado"}</div>
							</div>
						</div>

						{vagaDisponivel && showAgendarForm && (
							<div className={styles.agendarForm}>
								<label className={styles.title} htmlFor="modal-select-paciente">
									Paciente
								</label>
								<Select
									inputId="modal-select-paciente"
									classNamePrefix="react-select"
									placeholder={
										loadingAnimais ? "Carregando pacientes..." : "Selecione o paciente"
									}
									isLoading={loadingAnimais}
									isSearchable
									options={animalOptions}
									value={
										animalOptions.find((opt) => opt.value === selectedAnimalId) || null
									}
									onChange={(option) => {
										setSelectedAnimalId(option?.value ?? null);
										setAgendarErro("");
									}}
									noOptionsMessage={() => "Nenhum paciente encontrado"}
								/>
								{agendarErro && <div className={styles.errorText}>{agendarErro}</div>}
							</div>
						)}

						<div className={styles.div_button2}>
							{vagaDisponivel && !showAgendarForm && (
								<button
									type="button"
									onClick={() => setShowAgendarForm(true)}
									className={styles.button_agendar_vaga}
								>
									Agendar nesta vaga
								</button>
							)}
							{vagaDisponivel && showAgendarForm && (
								<>
									<button
										type="button"
										onClick={() => {
											setShowAgendarForm(false);
											setAgendarErro("");
										}}
										className={styles.button_reagendar_consulta}
										disabled={isSubmitting}
									>
										Cancelar
									</button>
									<button
										type="button"
										onClick={handleConfirmarAgendamento}
										className={styles.button_agendar_vaga}
										disabled={isSubmitting}
									>
										{isSubmitting ? "Agendando..." : "Confirmar"}
									</button>
								</>
							)}
							{temAgendamento && (
								<button
									type="button"
									onClick={() =>
										router.push(
											`/reagendarConsulta/${selectedVaga?.agendamento?.id}`
										)
									}
									className={styles.button_reagendar_consulta}
								>
									Reagendar
								</button>
							)}
							{temAgendamento && (
								<ExcluirButton
									itemId={selectedVaga.agendamento.id}
									onDelete={handleExcluirAgendamento}
								/>
							)}
						</div>
					</div>
				</div>
			</div>
		</div>
	);
};

export default ModalAgendamento;
