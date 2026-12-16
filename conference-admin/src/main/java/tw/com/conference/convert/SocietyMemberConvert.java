package tw.com.conference.convert;

import org.mapstruct.Mapper;

import tw.com.conference.pojo.DTO.addEntityDTO.AddSocietyMemberDTO;
import tw.com.conference.pojo.DTO.putEntityDTO.PutSocietyMemberDTO;
import tw.com.conference.pojo.entity.SocietyMember;
import tw.com.conference.pojo.excelPojo.SocietyMemberExcel;

@Mapper(componentModel = "spring")
public interface SocietyMemberConvert {

	SocietyMember excelToEntity(SocietyMemberExcel societyMemberExcel);

	SocietyMember addDTOToEntity(AddSocietyMemberDTO addSocietyMemberDTO);

	SocietyMember putDTOToEntity(PutSocietyMemberDTO putSocietyMemberDTO);

}
